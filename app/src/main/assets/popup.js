// popup.js - 完整版 (新增中鍵支援)
const MAX_AVATARS_DEFAULT = 5;
const MAX_AVATARS_UPCOMING = 3;

document.addEventListener('DOMContentLoaded', async () => {
  await loadData();
  
  document.getElementById('settingsBtn').addEventListener('click', () => {
    chrome.tabs.create({ url: 'settings.html' });
  });
  
  document.getElementById('refreshBtn').addEventListener('click', () => {
    const b = document.getElementById('refreshBtn');
    b.textContent = '⏳';
    chrome.runtime.sendMessage({ action: 'refresh' });
    setTimeout(() => { b.textContent = '🔄'; }, 4000);
  });
  
  chrome.storage.onChanged.addListener((changes) => {
    if (changes.status || changes.stream_data) {
      loadData();
    }
  });
});

async function loadData() {
  try {
    const data = await chrome.storage.local.get(['status', 'stream_data']);
    
    
    const status = data.status ? JSON.parse(data.status) : {};
    
    document.getElementById('loading').style.display = 'none';
    document.getElementById('content').style.display = 'block';
    
    document.getElementById('nextTime').textContent = status.nextNotification || '--:--:--';
    
    if (data.stream_data) {
      const streamData = JSON.parse(data.stream_data);
      console.log('載入直播資料:', streamData);
      
      // Holodex 直播中
      const holodexLive = (streamData.holodex_live || []).map(s => ({
        name: s.name,
        avatar: `https://holodex.net/statics/channelImg/${s.channelId}/100.png`,
        url: `https://youtu.be/${s.videoId}`
      }));
      
      // YouTube RSS 直播中
      const youtubeRssLive = (streamData.youtube_rss_live || []).map(s => ({
        name: s.name,
        avatar: s.avatar || 'https://www.youtube.com/favicon.ico',
        url: `https://youtu.be/${s.videoId}`
      }));
      
      // 合併直播中
      const liveStreams = [...holodexLive, ...youtubeRssLive];
      
      // Holodex 談動中
      const mentionStreams = (streamData.holodex_mention || []).map(s => ({
        name: s.name,
        avatar: `https://holodex.net/statics/channelImg/${s.channelId}/100.png`,
        url: `https://youtu.be/${s.videoId}`
      }));
      
      // Holodex 即將開始
      const holodexUpcoming = (streamData.holodex_upcoming || []).map(s => ({
        name: s.name,
        avatar: `https://holodex.net/statics/channelImg/${s.channelId}/100.png`,
        url: `https://youtu.be/${s.videoId}`
      }));
      
      // YouTube RSS 即將開始
      const youtubeRssUpcoming = (streamData.youtube_rss_upcoming || []).map(s => ({
        name: s.name,
        avatar: s.avatar || 'https://www.youtube.com/favicon.ico',
        url: `https://youtu.be/${s.videoId}`
      }));
      
      // 合併即將開始
      const upcomingStreams = [...holodexUpcoming, ...youtubeRssUpcoming];
      
      // Holodex 即將談動
      const upcomingMentionStreams = (streamData.holodex_upcoming_mention || []).map(s => ({
        name: s.name,
        avatar: `https://holodex.net/statics/channelImg/${s.channelId}/100.png`,
        url: `https://youtu.be/${s.videoId}`
      }));
      
      // Twitch - 直接使用 background 儲存的頭像 URL
      const twitchStreams = (streamData.twitch_live || []).map(s => ({
        name: s.name,
        avatar: s.avatar || 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100"><rect fill="%23ddd" width="100" height="100"/><text x="50%" y="50%" text-anchor="middle" dy=".3em" fill="%23999" font-size="40">?</text></svg>',
        url: `https://twitch.tv/${s.login}`
      }));
      
      // TwitCasting
      const tcStreams = (streamData.tc_live || []).map(s => ({
        name: s.name,
        avatar: s.image || 'https://twitcasting.tv/img/icons/icon-192x192.png',
        url: `https://twitcasting.tv/${s.userId}`
      }));
      
      renderAvatars('liveRow', liveStreams, MAX_AVATARS_DEFAULT);
      renderAvatars('mentionRow', mentionStreams, MAX_AVATARS_DEFAULT);
      renderAvatars('twitchRow', twitchStreams, MAX_AVATARS_DEFAULT);
      renderAvatars('tcRow', tcStreams, MAX_AVATARS_DEFAULT);
      renderAvatars('upcomingRow', upcomingStreams, MAX_AVATARS_UPCOMING);
      renderAvatars('upcomingMentionRow', upcomingMentionStreams, MAX_AVATARS_UPCOMING);
    } else {
      renderAvatars('liveRow', [], MAX_AVATARS_DEFAULT);
      renderAvatars('mentionRow', [], MAX_AVATARS_DEFAULT);
      renderAvatars('twitchRow', [], MAX_AVATARS_DEFAULT);
      renderAvatars('tcRow', [], MAX_AVATARS_DEFAULT);
      renderAvatars('upcomingRow', [], MAX_AVATARS_UPCOMING);
      renderAvatars('upcomingMentionRow', [], MAX_AVATARS_UPCOMING);
    }
    
  } catch (error) {
    console.error('載入資料錯誤:', error);
    document.getElementById('loading').textContent = '載入失敗';
  }
}

function renderAvatars(elementId, streams, maxAvatars) {
  const container = document.getElementById(elementId);
  container.innerHTML = '';
  
  if (streams.length === 0) {
    container.innerHTML = '<div class="empty">目前沒有直播</div>';
    return;
  }
  
  const showStreams = streams.slice(0, maxAvatars);
  showStreams.forEach(s => {
    const img = document.createElement('img');
    img.className = 'avatar';
    img.src = s.avatar;
    img.alt = s.name;
    img.title = s.name;
    
    img.addEventListener('click', () => chrome.tabs.create({ url: s.url, active: true }));
    
    img.onerror = () => {
      img.src = 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100"><rect fill="%23ddd" width="100" height="100"/><text x="50%" y="50%" text-anchor="middle" dy=".3em" fill="%23999" font-size="40">?</text></svg>';
    };
    container.appendChild(img);
  });
  
  if (streams.length > maxAvatars) {
    const more = document.createElement('span');
    more.className = 'more-count';
    more.textContent = `+${streams.length - maxAvatars}`;
    container.appendChild(more);
  }
}