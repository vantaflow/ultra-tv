// Pages publiques : connexion, inscription, envoi d'une source depuis le téléphone, choix de l'APK.
import { escapeHtml as e } from "../http.js";
import { ENVOYER_DICT, ENVOYER_DIR, ENVOYER_LANGS, ENVOYER_LANG_NAMES } from "../i18n/envoyer.js";
import { SITE_DICT } from "../i18n/site.js";
import { ico, jsonForScript, notice } from "../ui/components.js";
import { DONATE_DICT, DONATE_CURRENCY, PAYPAL_HOSTED_BUTTON_ID, PAYPAL_PLANS, PAYPAL_SUB_CLIENT_ID, PAYPAL_URL, PAYPAL_ME_URL, SITE_URL, donateCsp } from "../donate.js";
import { shell } from "../ui/layout.js";

const nextField = (next) => (next && next !== "/" ? `<input type="hidden" name="next" value="${e(next)}"/>` : "");

export function loginPage(n, err, next = "/", { lang = "fr", url = "/login" } = {}) {
  const dict = SITE_DICT[lang] || SITE_DICT.fr;
  const t = dict.login;
  const authMsg = err && dict.authErr[err] ? notice("err", dict.authErr[err]) : "";
  const nextQ = (nxt) => {
    let q = "";
    if (nxt && nxt !== "/") q += `?next=${encodeURIComponent(nxt)}`;
    if (lang !== "fr") q += (q ? "&" : "?") + `l=${lang}`;
    return q;
  };
  return shell(n, {
    title: t.title,
    ctx: "public",
    active: "/login",
    width: "narrow",
    loc: { lang, url },
    body: `
<div class="panel"><h1>${e(t.h1)}</h1><p class="sub">${e(t.sub)}</p>
${authMsg}
<form method="post" action="/login">${nextField(next)}
<label for="login">${e(t.userLabel)} <span class="hint">${e(t.userHint)}</span></label>
<input id="login" name="login" required autocomplete="username" autocapitalize="none" spellcheck="false" autofocus />
<label for="pw">${e(t.passLabel)}</label>
<input id="pw" name="password" type="password" required autocomplete="current-password" />
<div class="row"><button class="block" type="submit">${e(t.submit)}</button></div>
</form></div>
<p class="alt">${e(t.noAccount)} <a href="/signup${e(nextQ(next))}">${e(t.createAccount)}</a></p>`
  });
}


export function signupPage(n, err, next = "/", { lang = "fr", url = "/signup" } = {}) {
  const dict = SITE_DICT[lang] || SITE_DICT.fr;
  const t = dict.signup;
  const authMsg = err && dict.authErr[err] ? notice("err", dict.authErr[err]) : "";
  const nextQ = (nxt) => {
    let q = "";
    if (nxt && nxt !== "/") q += `?next=${encodeURIComponent(nxt)}`;
    if (lang !== "fr") q += (q ? "&" : "?") + `l=${lang}`;
    return q;
  };
  return shell(n, {
    title: t.title,
    ctx: "public",
    active: "/signup",
    width: "narrow",
    loc: { lang, url },
    body: `
<div class="panel"><h1>${e(t.h1)}</h1><p class="sub">${e(t.sub)}</p>
${authMsg}
<form method="post" action="/signup">${nextField(next)}
<label for="login">${e(dict.login.userLabel)} <span class="hint">${e(t.userHint)}</span></label>
<input id="login" name="login" required autocomplete="username" autocapitalize="none" spellcheck="false" minlength="3" maxlength="64" />
<label for="pw">${e(dict.login.passLabel)} <span class="hint">${e(t.passHint)}</span></label>
<input id="pw" name="password" type="password" required minlength="10" maxlength="200" autocomplete="new-password" />
<label for="pw2">${e(t.confirmPass)}</label>
<input id="pw2" name="confirm" type="password" required minlength="10" maxlength="200" autocomplete="new-password" />
<div class="note">${ico("info")}<span>${e(t.macNote)}</span></div>
<div class="row"><button class="block" type="submit">${e(t.submit)}</button></div>
</form></div>
<p class="alt">${e(t.alreadyAccount)} <a href="/login${e(nextQ(next))}">${e(t.haveAccount)}</a></p>`
  });
}


const envoiJs = (t) => `(function(){
var T=${jsonForScript(t)};
var f=document.getElementById('envoi-form');if(!f)return;
var kind=document.getElementById('kind'),code=document.getElementById('code'),msg=document.getElementById('envoi-msg'),btn=document.getElementById('send');
var groups={XTREAM:['g-url','g-user','g-pass'],M3U:['g-url'],STALKER:['g-url','g-mac'],GUIDE:['g-url'],VPN:['g-vpn']};
var ALL=['g-url','g-user','g-pass','g-mac','g-vpn'];
var LABEL={XTREAM:T.lblXtream,M3U:T.lblM3u,STALKER:T.lblStalker,GUIDE:T.lblGuide,VPN:T.lblXtream};
var HOLD={XTREAM:'http://server:8080',M3U:'http://example.com/list.m3u',STALKER:'http://portal:8080/c/',GUIDE:'https://example.com/guide.xml.gz',VPN:''};
function apply(){var k=kind.value,on=groups[k]||[];
ALL.forEach(function(id){var g=document.getElementById(id),show=on.indexOf(id)>=0;g.hidden=!show;g.querySelectorAll('input,textarea').forEach(function(i){i.disabled=!show;});});
document.getElementById('url').placeholder=HOLD[k];document.getElementById('l-url').firstChild.nodeValue=LABEL[k];}
kind.addEventListener('change',apply);apply();
var vf=document.getElementById('vpn-file');if(vf)vf.addEventListener('change',function(){var fl=vf.files&&vf.files[0];if(!fl)return;if(fl.size>6000){say('err',T.errVpn);return;}var rd=new FileReader();rd.onload=function(){document.getElementById('vpn').value=String(rd.result||'');};rd.readAsText(fl);});
function okVpn(v){return v.length<=6000&&/\[Interface\]/i.test(v)&&/\[Peer\]/i.test(v)&&/^\s*PrivateKey\s*=\s*\S+/im.test(v)&&/^\s*Address\s*=\s*\S+/im.test(v)&&/^\s*PublicKey\s*=\s*\S+/im.test(v)&&/^\s*Endpoint\s*=\s*\S+/im.test(v);}
document.getElementById('show-pw').addEventListener('change',function(e){document.getElementById('pass').type=e.target.checked?'text':'password';});
code.addEventListener('input',function(){var p=code.selectionStart;code.value=code.value.toUpperCase().replace(/[^A-Z0-9]/g,'').slice(0,6);});
function say(cls,t){msg.className='notice '+cls;msg.textContent=t;msg.hidden=false;}
var ERR={code:T.errCode,used:T.errUsed,url:T.errUrl,creds:T.errCreds,mac:T.errMac,kind:T.errKind,guide:T.errGuide,vpn:T.errVpn};
function okUrl(v){try{var u=new URL(v);return (u.protocol==='http:'||u.protocol==='https:')&&!!u.hostname;}catch(e){return false;}}
f.addEventListener('submit',function(ev){ev.preventDefault();msg.hidden=true;
var k=kind.value,c=code.value.trim(),url=document.getElementById('url').value.trim();
if(c.length!==6){say('err',ERR.code);return;}
if(k==='VPN'){var cfg=document.getElementById('vpn').value;if(!okVpn(cfg)){say('err',ERR.vpn);return;}send({code:c,kind:k,name:document.getElementById('name').value.trim(),config:cfg});return;}
if(!okUrl(url)){say('err',ERR.url);return;}
if(k==='GUIDE'&&!/\\.xml(\\.gz)?$/i.test(new URL(url).pathname)){say('err',ERR.guide);return;}
var body={code:c,kind:k,name:document.getElementById('name').value.trim(),url:url};
if(k==='XTREAM'){body.username=document.getElementById('user').value.trim();body.password=document.getElementById('pass').value;if(!body.username||!body.password){say('err',ERR.creds);return;}}
if(k==='STALKER'){body.mac=document.getElementById('mac').value.trim();if(!/^([0-9A-Fa-f]{2}[:-]?){5}[0-9A-Fa-f]{2}$/.test(body.mac)){say('err',ERR.mac);return;}}
send(body);});
function send(body){btn.disabled=true;
fetch('/api/envoi/send',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(body),credentials:'omit'})
.then(function(r){return r.json().catch(function(){return {};}).then(function(j){return {s:r.status,j:j};});})
.then(function(x){btn.disabled=false;
if(x.s===200&&x.j.ok){f.hidden=true;document.getElementById('envoi-done').hidden=false;msg.hidden=true;return;}
if(x.s===429){say('err',T.errRate);return;}
say('err',ERR[x.j.error]||T.errFail);})
.catch(function(){btn.disabled=false;say('err',T.errNet);});}
})();`;

/**
 * « Envoyer une playlist à ma TV » : formulaire public (code de la TV + source), dans la langue `lang`
 * (en/fr/es/ar/pl, déjà résolue par pickEnvoyerLang ; inconnue → anglais). `code` : celui du QR, déjà normalisé ou null.
 */
export function envoyerPage(n, { code = null, lang = "en" } = {}) {
  if (!ENVOYER_LANGS.includes(lang)) lang = "en";
  const t = ENVOYER_DICT[lang];
  const dir = ENVOYER_DIR[lang];
  const langLinks = ENVOYER_LANGS.map((l) => {
    const href = `/envoyer?${code ? `c=${encodeURIComponent(code)}&` : ""}l=${l}`;
    return `<a href="${e(href)}" data-lang="${l}" lang="${l}" hreflang="${l}"${l === lang ? ` aria-current="true"` : ""}>${e(ENVOYER_LANG_NAMES[l])}</a>`;
  }).join("");
  const res = shell(n, { title: t.title, ctx: "public", width: "narrow", body: `
<div class="panel"><h1>${e(t.h1)}</h1><p class="sub">${e(t.sub)}</p>
<ol class="steps" aria-label="${e(t.stepsLabel)}"><li>${e(t.step1)}</li><li>${e(t.step2)}</li><li>${e(t.step3)}</li></ol>
<div id="envoi-msg" class="notice err mt16" role="alert" hidden></div>
<div id="envoi-done" class="mt16" hidden>${notice("ok", t.done)}</div>
<form id="envoi-form" novalidate autocomplete="off">
<label for="code">${e(t.codeLabel)} <span class="hint">${e(t.codeHint)}</span></label>
<input id="code" name="code" dir="ltr" required maxlength="6" value="${e(code || "")}" autocapitalize="characters" autocomplete="off" spellcheck="false" inputmode="text" placeholder="K7Q2M9"/>
<label for="kind">${e(t.kindLabel)}</label>
<select id="kind" name="kind"><option value="XTREAM">${e(t.kindXtream)}</option><option value="M3U">${e(t.kindM3u)}</option><option value="STALKER">${e(t.kindStalker)}</option><option value="GUIDE">${e(t.kindGuide)}</option><option value="VPN">${e(t.kindVpn)}</option></select>
<label for="name">${e(t.nameLabel)} <span class="hint">${e(t.optional)}</span></label>
<input id="name" name="name" maxlength="64" placeholder="${e(t.namePh)}"/>
<div id="g-url"><label for="url" id="l-url">${e(t.urlLabel)}</label>
<input id="url" name="url" dir="ltr" type="url" required maxlength="2048" autocapitalize="none" autocomplete="off" spellcheck="false" placeholder="http://server:8080"/></div>
<div id="g-user"><label for="user">${e(t.userLabel)}</label>
<input id="user" name="username" dir="ltr" maxlength="256" autocapitalize="none" autocomplete="off" spellcheck="false"/></div>
<div id="g-pass"><label for="pass">${e(t.passLabel)}</label>
<input id="pass" name="password" dir="ltr" type="password" maxlength="256" autocapitalize="none" autocomplete="off" spellcheck="false"/>
<label class="row" for="show-pw"><input id="show-pw" type="checkbox"/> <span>${e(t.showPw)}</span></label></div>
<div id="g-vpn" hidden><label for="vpn">${e(t.lblVpn)}</label>
<textarea id="vpn" name="config" dir="ltr" rows="9" maxlength="6000" autocapitalize="none" autocomplete="off" spellcheck="false" placeholder="[Interface]&#10;PrivateKey = …&#10;Address = 10.0.0.2/32&#10;&#10;[Peer]&#10;PublicKey = …&#10;Endpoint = vpn.example.com:51820&#10;AllowedIPs = 0.0.0.0/0"></textarea>
<label for="vpn-file">${e(t.vpnFile)}</label>
<input id="vpn-file" type="file" accept=".conf,text/plain"/>
<p class="note">${e(t.vpnNote)}</p></div>
<div id="g-mac" hidden><label for="mac">${e(t.macLabel)}</label>
<input id="mac" name="mac" dir="ltr" maxlength="17" autocapitalize="characters" autocomplete="off" spellcheck="false" placeholder="00:1A:79:XX:XX:XX"/></div>
<div class="row"><button id="send" class="block" type="submit">${e(t.send)}</button></div>
</form>
<noscript><p class="note">${e(t.noscript)}</p></noscript>
<p class="note">${e(t.note)}</p>
</div>`,
    extra: `<script nonce="${n}">${envoiJs(t)}</script>`,
    loc: { lang, dir, skip: t.skip, themeBtn: t.themeBtn, themeLabels: { auto: t.themeAuto, light: t.themeLight, dark: t.themeDark }, themeChange: t.themeChange,
      foot: { github: t.footGithub, privacy: t.footPrivacy, navLabel: t.langLabel, langs: `<nav class="langs" aria-label="${e(t.langLabel)}">${langLinks}</nav>` } } });
  // La page dépend de l'URL, du cookie de préférence et d'Accept-Language : les caches doivent le savoir.
  res.headers.append("vary", "Cookie, Accept-Language");
  return res;
}


export function apkPage(n, { lang = "en", url = "/apk" } = {}) {
  const dict = SITE_DICT[lang] || SITE_DICT.en;
  const t = dict.apk;
  const opt = (href, title, size, note, primary = false) =>
    `<a class="${primary ? "button" : "button alt-btn"} block" href="${e(href)}"${primary ? " autofocus" : ""}><span><strong>${e(title)}</strong> · ${e(size)}<br/><small>${e(note)}</small></span></a>`;
  const res = shell(n, {
    title: t.title,
    ctx: "public",
    active: "/apk",
    width: "narrow",
    loc: { lang, url },
    body: `
<div class="panel"><h1>${e(t.h1)}</h1><p class="sub">${e(t.sub)}</p>
<div class="apk-list">
${opt("/download/android-arm64", t.arm64Title, "≈ 36 MB", t.arm64Desc, true)}
${opt("/download/android-32", t.arm32Title, "≈ 34 MB", t.arm32Desc)}
${opt("/download/android-universal", t.uTitle, "≈ 58 MB", t.uDesc)}
</div>
<div class="note">${ico("info")}<span>${e(t.note)}</span></div>
</div>
<p class="alt"><a href="https://github.com/vantaflow/ultra-tv/releases/latest">${e(t.ghLink)}</a></p>`
  });
  res.headers.append("vary", "Cookie, Accept-Language");
  return res;
}

/** Page hors ligne (PWA) : seule page mise en cache par le service worker, sans aucune donnée du compte. */
export function offlinePage(n, { lang = "fr", url = "/offline" } = {}) {
  const dict = SITE_DICT[lang] || SITE_DICT.fr;
  const t = dict.offline;
  return shell(n, {
    title: t.title,
    ctx: "public",
    width: "narrow",
    loc: { lang, url },
    body: `
<div class="panel"><h1>${e(t.h1)}</h1><p class="sub">${e(t.sub)}</p>
<div class="row"><a class="button block" href="/">${e(t.retry)}</a></div>
<div class="note">${ico("info")}<span>${e(t.note)}</span></div>
</div>`
  });
}

/**
 * Page de dons (/donate) : PayPal seul. Avec `clientId` (PAYPAL_CLIENT_ID), bouton PayPal hébergé (HostedButtons : montant libre,
 * PayPal ou carte, réglé dans le tableau de bord PayPal) ; sans, ou si le SDK ne charge pas, lien de paiement PayPal.
 */
export function donatePage(n, { lang = "en", clientId = null } = {}) {
  if (!ENVOYER_LANGS.includes(lang)) lang = "en";
  const t = DONATE_DICT[lang];
  const c = ENVOYER_DICT[lang];
  const dir = ENVOYER_DIR[lang];
  const langLinks = ENVOYER_LANGS.map((l) => `<a href="${e(`/donate?l=${l}`)}" data-lang="${l}" lang="${l}" hreflang="${l}"${l === lang ? ` aria-current="true"` : ""}>${e(ENVOYER_LANG_NAMES[l])}</a>`).join("");
  const direct = `<div class="row"><a class="button${clientId ? " alt-btn" : ""} block" id="pp-direct" href="${e(PAYPAL_URL)}" rel="noopener"${clientId ? "" : " autofocus"}>${e(clientId ? t.direct : t.paypal)}</a></div>`;
  const box = `pp-${PAYPAL_HOSTED_BUTTON_ID}`;
  const plans = PAYPAL_PLANS.map((p, i) => `<label class="pp-amt"><input type="radio" name="pp-plan" value="${e(p.id)}"${i === 1 ? " checked" : ""}/><span>${p.amount} €</span></label>`).join("");
  const hosted = clientId ? `<div class="pp-tabs" role="radiogroup"><label class="pp-amt"><input type="radio" name="pp-mode" value="once" checked/><span>${e(t.once)}</span></label><label class="pp-amt"><input type="radio" name="pp-mode" value="monthly"/><span>${e(t.monthly)}</span></label></div>
<div id="pp-once"><div id="${box}" class="pp-hosted"></div><p class="hint">${e(t.cardHint)}</p></div>
<div id="pp-monthly" hidden><div class="pp-amts">${plans}</div><div id="pp-sub" class="pp-hosted"></div><p class="hint">${e(t.monthlyNote)}</p><p class="hint" id="pp-sub-msg" role="status" aria-live="polite"></p></div>` : "";
  const body = `<div class="panel"><h1>${e(t.title)}</h1><p class="sub">${e(t.sub)}</p>${hosted}${direct}<div class="row"><a class="button alt-btn block" id="pp-me" href="${e(PAYPAL_ME_URL)}" rel="noopener">${e(t.me)} · paypal.me/pitivi</a></div><p class="hint">${e(t.paypalNote)}</p></div>`;
  const css = `<style nonce="${n}">.pp-tabs,.pp-amts{display:flex;gap:8px;flex-wrap:wrap;margin:8px 0}.pp-amt{position:relative}.pp-amt input{position:absolute;opacity:0;inset:0;margin:0;cursor:pointer}.pp-amt span{display:inline-block;min-width:64px;text-align:center;padding:9px 14px;border-radius:999px;border:1px solid currentColor;opacity:.75;font-weight:600}.pp-amt input:checked+span{opacity:1;background:#d9534f;border-color:#d9534f;color:#fff}.pp-amt input:focus-visible+span{outline:2px solid currentColor;outline-offset:2px}.pp-hosted{background:#fff;border-radius:14px;padding:12px;margin:12px 0;color-scheme:light}.pp-hosted:empty{display:none}.pp-hosted{color:#1a1a1a}.pp-hosted label{color:#4a4a4a}.pp-hosted input{background:#fff!important;color:#1a1a1a!important;border:1px solid #c9ccd1!important;box-shadow:none!important}</style>`;
  const extra = clientId ? `<script nonce="${n}" src="https://www.paypal.com/sdk/js?client-id=${encodeURIComponent(clientId)}&components=hosted-buttons&disable-funding=venmo&currency=${DONATE_CURRENCY}" data-csp-nonce="${n}" crossorigin="anonymous" defer></script>
<script nonce="${n}" src="https://www.paypal.com/sdk/js?client-id=${encodeURIComponent(PAYPAL_SUB_CLIENT_ID)}&vault=true&intent=subscription&components=buttons&disable-funding=venmo&currency=${DONATE_CURRENCY}" data-namespace="paypalSub" data-csp-nonce="${n}" defer></script>
<script nonce="${n}">(function(){var subMsg=document.getElementById("pp-sub-msg"),T=${JSON.stringify({ thanks: t.subThanks, error: t.error }).replace(/</g, "\\u003c")};
function go(){if(!window.paypal||!window.paypal.HostedButtons)return;window.paypal.HostedButtons({hostedButtonId:"${PAYPAL_HOSTED_BUTTON_ID}"}).render("#${box}");}
function sub(){if(!window.paypalSub||!window.paypalSub.Buttons)return;window.paypalSub.Buttons({style:{layout:"vertical",label:"subscribe"},
createSubscription:function(d,a){var p=document.querySelector('input[name="pp-plan"]:checked');return a.subscription.create({plan_id:p?p.value:"${PAYPAL_PLANS[1].id}"});},
onApprove:function(){subMsg.textContent=T.thanks;document.getElementById("pp-sub").hidden=true;location.href="/donate/merci?m=1&l=${lang}";},onError:function(){subMsg.textContent=T.error;}}).render("#pp-sub");}
document.querySelectorAll('input[name="pp-mode"]').forEach(function(r){r.addEventListener("change",function(){var m=r.value==="monthly";document.getElementById("pp-monthly").hidden=!m;document.getElementById("pp-once").hidden=m;});});
function all(){go();sub();}if(document.readyState==="complete")all();else window.addEventListener("load",all);})();</script>${css}` : "";
  const res = shell(n, { title: t.title, ctx: "public", width: "narrow", body, extra,
    loc: { lang, dir, skip: c.skip, themeBtn: c.themeBtn, themeLabels: { auto: c.themeAuto, light: c.themeLight, dark: c.themeDark }, themeChange: c.themeChange,
      foot: { github: c.footGithub, privacy: c.footPrivacy, navLabel: c.langLabel, langs: `<nav class="langs" aria-label="${e(c.langLabel)}">${langLinks}</nav>` } } });
  if (clientId) res.headers.set("content-security-policy", donateCsp(n));
  res.headers.append("vary", "Cookie, Accept-Language");
  return res;
}

/**
 * Page de remerciement après un don (/donate/merci) : retour du bouton hébergé et du lien de paiement PayPal (URL de retour
 * réglée dans le tableau de bord PayPal), et des abonnements (onApprove). `monthly` (?m=1) ajoute la ligne sur la résiliation.
 * Aucune donnée de paiement n'est lue ni affichée : la page remercie, sans rien vérifier.
 */
export function donateThanksPage(n, { lang = "en", monthly = false } = {}) {
  if (!ENVOYER_LANGS.includes(lang)) lang = "en";
  const t = DONATE_DICT[lang];
  const c = ENVOYER_DICT[lang];
  const dir = ENVOYER_DIR[lang];
  const q = monthly ? "&m=1" : "";
  const langLinks = ENVOYER_LANGS.map((l) => `<a href="${e(`/donate/merci?l=${l}${q}`)}" data-lang="${l}" lang="${l}" hreflang="${l}"${l === lang ? ` aria-current="true"` : ""}>${e(ENVOYER_LANG_NAMES[l])}</a>`).join("");
  const body = `<div class="panel" id="merci"><div class="heart" aria-hidden="true">♥</div><h1>${e(t.thanksTitle)}</h1><p class="sub">${e(t.thanksBody)}</p>${monthly ? `<p class="hint">${e(t.thanksMonthly)}</p>` : ""}<p class="hint">${e(t.thanksReceipt)}</p>
<div class="row"><a class="button block" href="${e(SITE_URL)}" autofocus>${e(t.thanksSite)}</a></div>
<div class="row"><a class="button alt-btn block" href="${e(`/donate?l=${lang}`)}">${e(t.thanksAgain)}</a></div></div>`;
  const extra = `<style nonce="${n}">#merci{text-align:center}#merci .heart{font-size:56px;line-height:1;color:#d9534f;margin:4px 0 8px}</style>`;
  const res = shell(n, { title: t.thanksTitle, ctx: "public", width: "narrow", body, extra,
    loc: { lang, dir, skip: c.skip, themeBtn: c.themeBtn, themeLabels: { auto: c.themeAuto, light: c.themeLight, dark: c.themeDark }, themeChange: c.themeChange,
      foot: { github: c.footGithub, privacy: c.footPrivacy, navLabel: c.langLabel, langs: `<nav class="langs" aria-label="${e(c.langLabel)}">${langLinks}</nav>` } } });
  res.headers.set("x-robots-tag", "noindex");
  res.headers.append("vary", "Cookie, Accept-Language");
  return res;
}
