// settings.js - 完整版
const FIXED_HOLODEX = {
  "UC5CwaMl1eIgY8h02uZw7u8A": "星街すいせい",
  "UC1DCedRgGHBdm81E1llLhOQ": "兎田ぺこら",
  "UCt30jJgChL8qeT9VPadidSw": "しぐれうい",
  "UCZlDXzGoo7d44bwdNObFacg": "天音かなた",
  "UC1CfXB_kRs3C-zaeTG3oGyg": "赤井はあと",
  "UCQ0UDLQCjY0rmuxCDE38FGg": "夏色まつり",
  "UCxsZ6NCzjU_t4YSxQLBcM5A": "saba",
  "UC9ruVYPv7yJmV0Rh0NKA-Lw": "Kson",
  "UCgmPnx-EEeOrZSg5Tiw7ZRQ": "Hakos Baelz",
  "UCrV1Hf5r8P148idjoSfrGEQ": "結城さくな",
  "UCXRlIK3Cw_TJIQC5kSJJQMg": "戌亥とこ",
  "UClS3cnIUM9yzsBPQzeyX_8Q": "雨海ルカ",
  "UC6T7TJZbW6nO-qsc5coo8Pg": "dooby",
  "UCWCc8tO-uUl_7SJXIKJACMw": "神楽めあ",
  "UCNskpCCH661BeRJkN8n8d-A": "白玖ウタノ",
  "UCLIpj4TmXviSTNE_U5WG_Ug": "海月雲ろあ",
  "UCC0i9nECi4Gz7TU63xZwodg": "白雪みしろ",
  "UCHj_mh57PVMXhAUDphUQDFA": "HAACHAMA",
  "UC6ixLgVB4D6ucEXb4VhZ-PA": "毒ヶ衣ちなみ",
  "UCQYy35PowPpc6ImRH1TQgcw": "従井ノラ",
  "UCo6mwsozDGMW0UNGowBJGhg": "昏昏アリア",
  "UCSH2LgTRhPCsaVPW_emgDJg": "涼風しとら",
  "UCbA74nSnIScrPLosct0ZjEA": "桜あおい",
  "UCvOpPp1upxcTHyl0pFJTnHw": "Suzullan",
  "UCHnbtVLZYGuKkGh6iFxxTpw": "杏夜 くもり",
  "UC3GangzfplnY9jiahVA1jZA": "ステラ・マクダウェル",
  "UCg63a3lk6PNeWhVvMRM_mrQ": "小野町 春香",
  "UCUcEkZWABS17ySRzR9W1Bxg": "月見 ひとか",
  "UCg4x4QmjPx0I1HNQp9h1xvg": "Ren.ch戌月れん",
  "UCh03lxwbX8zXkeGyOMZJ9Ow": "YuuRi Channel",
  "UC22BVlBsZc6ta3Dqz75NU6Q": "飯田ぽち。【Iida Pochi.】",
  "UC3xQCiEPSkco54WhuiDcngw": "YOSHIKA⁂Ch.",
  "UCJABeTIKrhExlG6tBTov_ZA": "ブランク・ウリカ - Blanc Ulica -",
  "UCi2IRVADWRCkrZdAPwEw_dg": "Yoto 夜都 | JP Vtuber",
  "UCDqno_7LWobowaVc_vzUuCA": "稍 麦 - yayamugi -",
  "UCAoKkBp0Qj0xW0NEOp7G4hw": "渚沢シチ / Shichi Channel【ミクスト】",
  "UCKCb7zirdauYVUPokYvoNTQ": "海琳あおい / Mitama Aoi",
  "UCT16mw3e7Lm8DZzjnRfealg": "MIONch.蒼羽未音"
};

const FIXED_TWITCH = {
  "suzullan": "Suzullan",
  "ksonsouchou": "Kson",
  "aria_konkon": "昏昏アリア",
  "kagura0mea": "神楽めあ",
  "dooby3d": "dooby",
  "aira_ia": "藍来いあ."
};

const FIXED_YOUTUBE_RSS = {
  "UCUcEkZWABS17ySRzR9W1Bxg": "月見 ひとか",
  "UCQ7yYpLWl_eXAS2feksGt2w": "紫悠",
  "UCs5IEZruT4PpR8FiAwYWF4g": "藍来いあ."
};

const FIXED_TC = {
  "c:setuna_amatukaze_": "✙刹那さん✙@寒色系voice。",
  "suinedayo_o": "水音𝓢𝓤𝓘𝓝𝓔",
  "ruaruago": "或那るあ",
  "natsuiromatsuri": "夏色まつり🏮",
  "yui_hizuki": "緋月ゆい🐧🎴",
  "onomachi_haruka": "小野町春香♨にじさんじ所属🌈🕒",
  "inui_toko": "戌亥とこ🍹",
  "kurusu72me": "来栖夏芽🐏🎵にじさんじの新人作家",
  "aira_ia_": "藍来いあ.",
  "346_shirayuki": "白雪みしろ❄🪽"
};

let holodexChannels = {};
let twitchChannels = {};
let tcChannels = {};
let youtubeRssChannels = {};

async function load() {
  const data = await chrome.storage.local.get([
    'holodex_key', 'holodex_channels',
    'twitch_id', 'twitch_secret', 'twitch_channels',
    'tc_key', 'tc_channels',
    'youtube_rss_channels',
    'settings', 'status', 'stream_data'
  ]);
  
  if (data.holodex_key) document.getElementById('holodexKey').value = data.holodex_key;
  if (data.twitch_id) document.getElementById('twitchId').value = data.twitch_id;
  if (data.twitch_secret) document.getElementById('twitchSecret').value = data.twitch_secret;
  if (data.tc_key) document.getElementById('tcKey').value = data.tc_key;
  
  if (data.holodex_channels) {
    holodexChannels = JSON.parse(data.holodex_channels);
  } else {
    holodexChannels = { ...FIXED_HOLODEX };
    await chrome.storage.local.set({ holodex_channels: JSON.stringify(holodexChannels) });
  }
  
  let needUpdateHolodex = false;
  for (const [id, name] of Object.entries(FIXED_HOLODEX)) {
    if (!holodexChannels[id]) {
      holodexChannels[id] = name;
      needUpdateHolodex = true;
    }
  }
  if (needUpdateHolodex) {
    await chrome.storage.local.set({ holodex_channels: JSON.stringify(holodexChannels) });
  }
  renderHolodex();
  
  if (data.twitch_channels) {
    twitchChannels = JSON.parse(data.twitch_channels);
  } else {
    twitchChannels = { ...FIXED_TWITCH };
    await chrome.storage.local.set({ twitch_channels: JSON.stringify(twitchChannels) });
  }
  
  let needUpdateTwitch = false;
  for (const [id, name] of Object.entries(FIXED_TWITCH)) {
    if (!twitchChannels[id]) {
      twitchChannels[id] = name;
      needUpdateTwitch = true;
    }
  }
  if (needUpdateTwitch) {
    await chrome.storage.local.set({ twitch_channels: JSON.stringify(twitchChannels) });
  }
  renderTwitch();
  
  if (data.tc_channels) {
    tcChannels = JSON.parse(data.tc_channels);
  } else {
    tcChannels = { ...FIXED_TC };
    await chrome.storage.local.set({ tc_channels: JSON.stringify(tcChannels) });
  }
  
  let needUpdateTC = false;
  for (const [id, name] of Object.entries(FIXED_TC)) {
    if (!tcChannels[id]) {
      tcChannels[id] = name;
      needUpdateTC = true;
    }
  }
  if (needUpdateTC) {
    await chrome.storage.local.set({ tc_channels: JSON.stringify(tcChannels) });
  }
  renderTC();
  
  // YouTube RSS
  if (data.youtube_rss_channels) {
    youtubeRssChannels = JSON.parse(data.youtube_rss_channels);
  } else {
    youtubeRssChannels = { ...FIXED_YOUTUBE_RSS };
    await chrome.storage.local.set({ youtube_rss_channels: JSON.stringify(youtubeRssChannels) });
  }
  
  let needUpdateYoutubeRss = false;
  for (const [id, name] of Object.entries(FIXED_YOUTUBE_RSS)) {
    if (!youtubeRssChannels[id]) {
      youtubeRssChannels[id] = name;
      needUpdateYoutubeRss = true;
    }
  }
  if (needUpdateYoutubeRss) {
    await chrome.storage.local.set({ youtube_rss_channels: JSON.stringify(youtubeRssChannels) });
  }
  renderYoutubeRss();
  
  if (data.settings) {
    const s = data.settings;
    document.getElementById('holodexLive').checked = s.holodex?.live ?? true;
    document.getElementById('holodexMention').checked = s.holodex?.mention ?? true;
    document.getElementById('holodexUpcoming').checked = s.holodex?.upcoming ?? true;
    document.getElementById('holodexUpcomingMention').checked = s.holodex?.upcomingMention ?? true;
    document.getElementById('twitchLive').checked = s.twitch?.live ?? true;
    document.getElementById('tcLive').checked = s.tc?.live ?? true;
    document.getElementById('youtubeRssLive').checked = s.youtubeRss?.live ?? true;
    document.getElementById('youtubeRssUpcoming').checked = s.youtubeRss?.upcoming ?? true;
    
    if (s.notifyMode === 'recent') {
      document.getElementById('notifyRecent').checked = true;
    } else {
      document.getElementById('notifyAll').checked = true;
    }
    
    document.getElementById('enable10Min').checked = s.enable10Min ?? false;
    const wr = s.widgetRows || {};
    const legacyUp = s.widgetUpcoming ?? true;
    document.getElementById('widgetRowLive').checked = wr.live ?? true;
    document.getElementById('widgetRowMention').checked = wr.mention ?? true;
    document.getElementById('widgetRowTwitch').checked = wr.twitch ?? true;
    document.getElementById('widgetRowTc').checked = wr.tc ?? true;
    document.getElementById('widgetRowUpcoming').checked = wr.upcoming ?? legacyUp;
    document.getElementById('widgetRowUpcomingMention').checked = wr.upcomingMention ?? legacyUp;
  }
  
  if (data.status) {
    updateStatus(JSON.parse(data.status));
  }
  if (data.stream_data) {
    updateAvatars(JSON.parse(data.stream_data));
  }
}

function updateStatus(s) {
  document.getElementById('lastCheck').textContent = s.lastCheck || '-';
  document.getElementById('nextCheck').textContent = s.nextNotification || '-';
}

async function updateAvatars(streamData) {
  // Holodex 直播中
  const holodexLive = (streamData.holodex_live || []).map(s => ({
    avatar: `https://holodex.net/statics/channelImg/${s.channelId}/100.png`,
    url: `https://youtu.be/${s.videoId}`,
    name: s.name
  }));
  
  // YouTube RSS 直播中
  const youtubeRssLive = (streamData.youtube_rss_live || []).map(s => ({
    avatar: s.avatar || 'https://www.youtube.com/favicon.ico',
    url: `https://youtu.be/${s.videoId}`,
    name: s.name
  }));
  
  // 合併直播中
  const liveStreams = [...holodexLive, ...youtubeRssLive];
  renderAvatarSection('liveAvatars', liveStreams);
  
  // Holodex 聯動中
  const mentionStreams = (streamData.holodex_mention || []).map(s => ({
    avatar: `https://holodex.net/statics/channelImg/${s.channelId}/100.png`,
    url: `https://youtu.be/${s.videoId}`,
    name: s.name
  }));
  renderAvatarSection('mentionAvatars', mentionStreams);
  
  // Holodex 即將開始
  const holodexUpcoming = (streamData.holodex_upcoming || []).map(s => ({
    avatar: `https://holodex.net/statics/channelImg/${s.channelId}/100.png`,
    url: `https://youtu.be/${s.videoId}`,
    name: s.name
  }));
  
  // YouTube RSS 即將開始
  const youtubeRssUpcoming = (streamData.youtube_rss_upcoming || []).map(s => ({
    avatar: s.avatar || 'https://www.youtube.com/favicon.ico',
    url: `https://youtu.be/${s.videoId}`,
    name: s.name
  }));
  
  // 合併即將開始
  const upcomingStreams = [...holodexUpcoming, ...youtubeRssUpcoming];
  renderAvatarSection('upcomingAvatars', upcomingStreams);
  
  // Holodex 即將聯動
  const upcomingMentionStreams = (streamData.holodex_upcoming_mention || []).map(s => ({
    avatar: `https://holodex.net/statics/channelImg/${s.channelId}/100.png`,
    url: `https://youtu.be/${s.videoId}`,
    name: s.name
  }));
  renderAvatarSection('upcomingMentionAvatars', upcomingMentionStreams);
  
  // Twitch - 直接使用 background 儲存的頭像 URL
  const twitchStreams = (streamData.twitch_live || []).map(s => ({
    avatar: s.avatar || 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100"><rect fill="%23ddd" width="100" height="100"/><text x="50%" y="50%" text-anchor="middle" dy=".3em" fill="%23999" font-size="40">?</text></svg>',
    url: `https://twitch.tv/${s.login}`,
    name: s.name
  }));
  renderAvatarSection('twitchAvatars', twitchStreams);
  
  // TwitCasting
  const tcStreams = (streamData.tc_live || []).map(s => ({
    avatar: s.image || 'https://twitcasting.tv/img/icons/icon-192x192.png',
    url: `https://twitcasting.tv/${s.userId}`,
    name: s.name
  }));
  renderAvatarSection('tcAvatars', tcStreams);
}

// settings.js - 只需修改 renderAvatarSection 函數

function renderAvatarSection(elementId, streams) {
  const container = document.getElementById(elementId);
  container.innerHTML = '';
  
  if (streams.length === 0) {
    container.innerHTML = '<div class="empty-stat">無</div>';
    return;
  }
  
  streams.forEach(s => {
    const img = document.createElement('img');
    img.className = 'avatar-small';
    img.src = s.avatar;
    img.alt = s.name;
    img.title = s.name;
    
    img.addEventListener('click', () => chrome.tabs.create({ url: s.url, active: true }));
    
    img.onerror = () => {
      img.src = 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100"><rect fill="%23ddd" width="100" height="100"/><text x="50%" y="50%" text-anchor="middle" dy=".3em" fill="%23999" font-size="40">?</text></svg>';
    };
    container.appendChild(img);
  });
}

async function saveSettings() {
  const settings = {
    holodex: {
      live: document.getElementById('holodexLive').checked,
      mention: document.getElementById('holodexMention').checked,
      upcoming: document.getElementById('holodexUpcoming').checked,
      upcomingMention: document.getElementById('holodexUpcomingMention').checked
    },
    twitch: {
      live: document.getElementById('twitchLive').checked
    },
    tc: {
      live: document.getElementById('tcLive').checked
    },
    youtubeRss: {
      live: document.getElementById('youtubeRssLive').checked,
      upcoming: document.getElementById('youtubeRssUpcoming').checked
    },
    notifyMode: document.querySelector('input[name="notifyMode"]:checked').value,
    enable10Min: document.getElementById('enable10Min').checked,
    widgetRows: {
      live: document.getElementById('widgetRowLive').checked,
      mention: document.getElementById('widgetRowMention').checked,
      twitch: document.getElementById('widgetRowTwitch').checked,
      tc: document.getElementById('widgetRowTc').checked,
      upcoming: document.getElementById('widgetRowUpcoming').checked,
      upcomingMention: document.getElementById('widgetRowUpcomingMention').checked
    }
  };
  await chrome.storage.local.set({ settings });
}

function renderHolodex() {
  const list = document.getElementById('holodexList');
  if (Object.keys(holodexChannels).length === 0) {
    list.innerHTML = '<div class="empty">尚無頻道</div>';
    return;
  }
  list.innerHTML = '';
  
  const customChannels = Object.entries(holodexChannels).filter(([id]) => !FIXED_HOLODEX[id]);
  customChannels.forEach(([id, name]) => {
    const div = document.createElement('div');
    div.className = 'channel-item';
    div.innerHTML = `
      <span class="channel-name">${name} (${id})</span>
      <button class="del-btn" data-id="${id}">刪除</button>
    `;
    div.querySelector('.del-btn').addEventListener('click', () => delHolodex(id));
    list.appendChild(div);
  });
  
  Object.entries(FIXED_HOLODEX).forEach(([id, name]) => {
    const div = document.createElement('div');
    div.className = 'channel-item';
    div.innerHTML = `
      <span class="channel-name">${name} 📌</span>
      <button class="del-btn" disabled style="opacity: 0.3; cursor: not-allowed;" title="固定名單無法刪除">🔒</button>
    `;
    list.appendChild(div);
  });
}

async function addHolodex() {
  const id = document.getElementById('holodexId').value.trim();
  if (!id) return alert('請填寫頻道 ID');
  
  const apiKey = document.getElementById('holodexKey').value.trim();
  if (!apiKey) return alert('請先設定 Holodex API Key');
  
  const addBtn = document.getElementById('holodexAdd');
  const originalText = addBtn.textContent;
  addBtn.textContent = '查詢中...';
  addBtn.disabled = true;
  
  try {
    const response = await fetch(`https://holodex.net/api/v2/channels/${id}`, {
      method: 'GET',
      headers: { 'X-APIKEY': apiKey }
    });
    
    const data = await response.json();
    
    if (data && data.name) {
      holodexChannels[id] = data.name;
      await chrome.storage.local.set({ holodex_channels: JSON.stringify(holodexChannels) });
      document.getElementById('holodexId').value = '';
      renderHolodex();
    } else {
      alert('找不到此頻道');
    }
  } catch (error) {
    alert('查詢失敗,請檢查 ID 或網路連線');
  } finally {
    addBtn.textContent = originalText;
    addBtn.disabled = false;
  }
}

async function delHolodex(id) {
  if (FIXED_HOLODEX[id]) {
    alert('此頻道為固定名單,無法刪除!');
    return;
  }
  
  if (!confirm('確定刪除?')) return;
  delete holodexChannels[id];
  await chrome.storage.local.set({ holodex_channels: JSON.stringify(holodexChannels) });
  renderHolodex();
}

function renderTwitch() {
  const list = document.getElementById('twitchList');
  if (Object.keys(twitchChannels).length === 0) {
    list.innerHTML = '<div class="empty">尚無頻道</div>';
    return;
  }
  list.innerHTML = '';
  
  const customChannels = Object.entries(twitchChannels).filter(([id]) => !FIXED_TWITCH[id]);
  customChannels.forEach(([login, name]) => {
    const div = document.createElement('div');
    div.className = 'channel-item';
    div.innerHTML = `
      <span class="channel-name">${name} (${login})</span>
      <button class="del-btn" data-id="${login}">刪除</button>
    `;
    div.querySelector('.del-btn').addEventListener('click', () => delTwitch(login));
    list.appendChild(div);
  });
  
  Object.entries(FIXED_TWITCH).forEach(([login, name]) => {
    const div = document.createElement('div');
    div.className = 'channel-item';
    div.innerHTML = `
      <span class="channel-name">${name} 📌</span>
      <button class="del-btn" disabled style="opacity: 0.3; cursor: not-allowed;" title="固定名單無法刪除">🔒</button>
    `;
    list.appendChild(div);
  });
}

async function addTwitch() {
  const login = document.getElementById('twitchLogin').value.trim().toLowerCase();
  const name = document.getElementById('twitchName').value.trim();
  if (!login || !name) return alert('請填寫完整');
  
  twitchChannels[login] = name;
  await chrome.storage.local.set({ twitch_channels: JSON.stringify(twitchChannels) });
  document.getElementById('twitchLogin').value = '';
  document.getElementById('twitchName').value = '';
  renderTwitch();
}

async function delTwitch(login) {
  if (FIXED_TWITCH[login]) {
    alert('此頻道為固定名單,無法刪除!');
    return;
  }
  
  if (!confirm('確定刪除?')) return;
  delete twitchChannels[login];
  await chrome.storage.local.set({ twitch_channels: JSON.stringify(twitchChannels) });
  renderTwitch();
}

function renderTC() {
  const list = document.getElementById('tcList');
  if (Object.keys(tcChannels).length === 0) {
    list.innerHTML = '<div class="empty">尚無頻道</div>';
    return;
  }
  list.innerHTML = '';
  
  const customChannels = Object.entries(tcChannels).filter(([user]) => !FIXED_TC[user]);
  customChannels.forEach(([user, name]) => {
    const div = document.createElement('div');
    div.className = 'channel-item';
    div.innerHTML = `
      <span class="channel-name">${name} (${user})</span>
      <button class="del-btn" data-id="${user}">刪除</button>
    `;
    div.querySelector('.del-btn').addEventListener('click', () => delTC(user));
    list.appendChild(div);
  });
  
  Object.entries(FIXED_TC).forEach(([user, name]) => {
    const div = document.createElement('div');
    div.className = 'channel-item';
    div.innerHTML = `
      <span class="channel-name">${name} 📌</span>
      <button class="del-btn" disabled style="opacity: 0.3; cursor: not-allowed;" title="固定名單無法刪除">🔒</button>
    `;
    list.appendChild(div);
  });
}

async function addTC() {
  const user = document.getElementById('tcUser').value.trim();
  const name = document.getElementById('tcName').value.trim();
  if (!user || !name) return alert('請填寫完整');
  
  tcChannels[user] = name;
  await chrome.storage.local.set({ tc_channels: JSON.stringify(tcChannels) });
  document.getElementById('tcUser').value = '';
  document.getElementById('tcName').value = '';
  renderTC();
}

async function delTC(user) {
  if (!confirm('確定刪除?')) return;
  delete tcChannels[user];
  await chrome.storage.local.set({ tc_channels: JSON.stringify(tcChannels) });
  renderTC();
}

// YouTube RSS 相關函數
function renderYoutubeRss() {
  const list = document.getElementById('youtubeRssList');
  if (Object.keys(youtubeRssChannels).length === 0) {
    list.innerHTML = '<div class="empty">尚無頻道</div>';
    return;
  }
  list.innerHTML = '';
  
  const customChannels = Object.entries(youtubeRssChannels).filter(([id]) => !FIXED_YOUTUBE_RSS[id]);
  customChannels.forEach(([id, name]) => {
    const div = document.createElement('div');
    div.className = 'channel-item';
    div.innerHTML = `
      <span class="channel-name">${name} (${id})</span>
      <button class="del-btn" data-id="${id}">刪除</button>
    `;
    div.querySelector('.del-btn').addEventListener('click', () => delYoutubeRss(id));
    list.appendChild(div);
  });
  
  Object.entries(FIXED_YOUTUBE_RSS).forEach(([id, name]) => {
    const div = document.createElement('div');
    div.className = 'channel-item';
    div.innerHTML = `
      <span class="channel-name">${name} 📌</span>
      <button class="del-btn" disabled style="opacity: 0.3; cursor: not-allowed;" title="固定名單無法刪除">🔒</button>
    `;
    list.appendChild(div);
  });
}

async function addYoutubeRss() {
  const id = document.getElementById('youtubeRssId').value.trim();
  if (!id) return alert('請填寫頻道 ID');
  
  const addBtn = document.getElementById('youtubeRssAdd');
  const originalText = addBtn.textContent;
  addBtn.textContent = '查詢中...';
  addBtn.disabled = true;
  
  try {
    const res = await fetch(`https://www.youtube.com/feeds/videos.xml?channel_id=${id}`, { cache: "no-store" });
    const text = await res.text();
    const xml = new DOMParser().parseFromString(text, "text/xml");
    const title = xml.querySelector("title");
    
    if (title && title.textContent && title.textContent !== 'YouTube') {
      const channelName = title.textContent;
      youtubeRssChannels[id] = channelName;
      await chrome.storage.local.set({ youtube_rss_channels: JSON.stringify(youtubeRssChannels) });
      document.getElementById('youtubeRssId').value = '';
      renderYoutubeRss();
    } else {
      alert('找不到此頻道');
    }
  } catch (error) {
    alert('查詢失敗,請檢查 ID 或網路連線');
  } finally {
    addBtn.textContent = originalText;
    addBtn.disabled = false;
  }
}

async function delYoutubeRss(id) {
  if (FIXED_YOUTUBE_RSS[id]) {
    alert('此頻道為固定名單,無法刪除!');
    return;
  }
  
  if (!confirm('確定刪除?')) return;
  delete youtubeRssChannels[id];
  await chrome.storage.local.set({ youtube_rss_channels: JSON.stringify(youtubeRssChannels) });
  renderYoutubeRss();
}

async function checkNow() {
  const btn = document.getElementById('checkBtn');
  btn.textContent = '檢查中...';
  btn.disabled = true;
  
  try {
    await chrome.runtime.sendMessage({ action: 'checkNow' });
    setTimeout(() => {
      btn.textContent = '🔄 立即檢查所有平台';
      btn.disabled = false;
    }, 2000);
  } catch (e) {
    alert('檢查失敗: ' + e.message);
    btn.textContent = '🔄 立即檢查所有平台';
    btn.disabled = false;
  }
}

document.getElementById('holodexKey').addEventListener('change', (e) => {
  chrome.storage.local.set({ holodex_key: e.target.value });
});

document.getElementById('twitchId').addEventListener('change', (e) => {
  chrome.storage.local.set({ twitch_id: e.target.value });
});

document.getElementById('twitchSecret').addEventListener('change', (e) => {
  chrome.storage.local.set({ twitch_secret: e.target.value });
});

document.getElementById('tcKey').addEventListener('change', (e) => {
  chrome.storage.local.set({ tc_key: e.target.value });
});

document.getElementById('holodexLive').addEventListener('change', saveSettings);
document.getElementById('holodexMention').addEventListener('change', saveSettings);
document.getElementById('holodexUpcoming').addEventListener('change', saveSettings);
document.getElementById('holodexUpcomingMention').addEventListener('change', saveSettings);
document.getElementById('twitchLive').addEventListener('change', saveSettings);
document.getElementById('tcLive').addEventListener('change', saveSettings);
document.getElementById('youtubeRssLive').addEventListener('change', saveSettings);
document.getElementById('youtubeRssUpcoming').addEventListener('change', saveSettings);
document.getElementById('notifyAll').addEventListener('change', saveSettings);
document.getElementById('notifyRecent').addEventListener('change', saveSettings);
document.getElementById('enable10Min').addEventListener('change', saveSettings);
document.getElementById('widgetRowLive').addEventListener('change', saveSettings);
document.getElementById('widgetRowMention').addEventListener('change', saveSettings);
document.getElementById('widgetRowTwitch').addEventListener('change', saveSettings);
document.getElementById('widgetRowTc').addEventListener('change', saveSettings);
document.getElementById('widgetRowUpcoming').addEventListener('change', saveSettings);
document.getElementById('widgetRowUpcomingMention').addEventListener('change', saveSettings);

document.getElementById('holodexAdd').addEventListener('click', addHolodex);
document.getElementById('twitchAdd').addEventListener('click', addTwitch);
document.getElementById('tcAdd').addEventListener('click', addTC);
document.getElementById('youtubeRssAdd').addEventListener('click', addYoutubeRss);

document.getElementById('checkBtn').addEventListener('click', checkNow);

chrome.storage.onChanged.addListener((changes) => {
  if (changes.status) {
    updateStatus(JSON.parse(changes.status.newValue));
  }
  if (changes.stream_data) {
    updateAvatars(JSON.parse(changes.stream_data.newValue));
  }
});

load();