package com.pocketlab.lanflash;

/** 内嵌网页：深色、响应式，支持拖拽/选择上传、手机剪贴板直传到电脑，以及已收文件列表下载。 */
public class WebPage {
    public static String html() {
        return "<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>局域网闪传</title><style>"
                + ":root{color-scheme:dark}*{box-sizing:border-box}"
                + "body{margin:0;background:#0E1B2A;color:#E8F1FA;font-family:-apple-system,'Segoe UI','PingFang SC','Microsoft YaHei',sans-serif}"
                + ".wrap{max-width:760px;margin:0 auto;padding:28px 18px 60px}"
                + "h1{font-size:26px;margin:0 0 6px;color:#5BC0FF}.sub{color:#8FA6BC;font-size:14px;line-height:1.6;margin-bottom:22px}"
                + ".card{background:#14263A;border:1px solid #223B55;border-radius:16px;padding:18px;margin-bottom:16px}"
                + "h2{font-size:16px;margin:0 0 12px;color:#DCEBFA}"
                + "#drop{border:2px dashed #35577A;border-radius:14px;padding:30px 16px;text-align:center;color:#9DB5CC;transition:.2s;cursor:pointer}"
                + "#drop.hover{border-color:#5BC0FF;background:#182F47;color:#E8F1FA}"
                + "button{background:#5BC0FF;color:#06131F;border:0;border-radius:10px;padding:11px 18px;font-size:15px;font-weight:600;cursor:pointer}"
                + "button:disabled{opacity:.5;cursor:default}"
                + "textarea{width:100%;min-height:92px;background:#0E1B2A;color:#E8F1FA;border:1px solid #2A4763;border-radius:10px;padding:11px;font-size:14px;resize:vertical}"
                + ".row{display:flex;gap:10px;align-items:center;flex-wrap:wrap;margin-top:10px}"
                + ".item{display:flex;justify-content:space-between;gap:10px;padding:10px 0;border-bottom:1px solid #1E354D;font-size:14px}"
                + ".item:last-child{border-bottom:0}.item a{color:#5BC0FF;text-decoration:none;word-break:break-all}.meta{color:#8FA6BC;white-space:nowrap}"
                + "#status{font-size:13px;color:#8FA6BC;margin-top:10px;min-height:18px}.empty{color:#7C94AC;font-size:13px}"
                + "</style></head><body><div class=\"wrap\">"
                + "<h1>局域网闪传</h1><div class=\"sub\">同一个 Wi-Fi 下，这台电脑的浏览器与手机直接互传：文件不上传云端，只走本地局域网。</div>"
                + "<div class=\"card\"><h2>电脑 → 手机</h2><div id=\"drop\">把文件拖到这里，或 <b>点击选择文件</b><br><span style=\"font-size:12px\">支持多个文件，大文件自动分块读取上传</span></div><div id=\"status\"></div></div>"
                + "<div class=\"card\"><h2>剪贴板文字 → 手机</h2><textarea id=\"txt\" placeholder=\"粘贴一段文字，点发送后会存成手机的文本文件\"></textarea><div class=\"row\"><button id=\"sendTxt\">发送文字</button></div></div>"
                + "<div class=\"card\"><h2>手机收到的文件</h2><div id=\"list\" class=\"empty\">加载中…</div></div>"
                + "</div><script>"
                + "const $=id=>document.getElementById(id);const st=$('status');const drop=$('drop');"
                + "const inp=document.createElement('input');inp.type='file';inp.multiple=true;inp.style.display='none';document.body.appendChild(inp);"
                + "drop.onclick=()=>inp.click();inp.onchange=()=>up([...inp.files]);"
                + "drop.ondragover=e=>{e.preventDefault();drop.classList.add('hover')};drop.ondragleave=()=>drop.classList.remove('hover');"
                + "drop.ondrop=e=>{e.preventDefault();drop.classList.remove('hover');up([...e.dataTransfer.files])};"
                + "async function up(fs){if(!fs.length)return;for(const f of fs){st.textContent='正在上传 '+f.name+' …';try{const r=await fetch('upload?name='+encodeURIComponent(f.name),{method:'PUT',headers:{'Content-Type':'application/octet-stream'},body:f});const j=await r.json();if(!j.ok)throw new Error(j.error||'上传失败');st.textContent='已上传：'+f.name+'（'+fmt(f.size)+'）';}catch(e){st.textContent='上传失败：'+e.message}}inp.value='';load();}"
                + "function fmt(n){if(n<1024)return n+' B';if(n<1048576)return (n/1024).toFixed(1)+' KB';if(n<1073741824)return (n/1048576).toFixed(1)+' MB';return (n/1073741824).toFixed(2)+' GB'}"
                + "$('sendTxt').onclick=async()=>{const t=$('txt').value;if(!t.trim()){st.textContent='先输入文字';return}st.textContent='正在发送文字…';try{const r=await fetch('text',{method:'POST',headers:{'Content-Type':'text/plain;charset=utf-8'},body:t});const j=await r.json();if(!j.ok)throw new Error(j.error||'失败');$('txt').value='';st.textContent='文字已发送到手机';}catch(e){st.textContent='发送失败：'+e.message}load();};"
                + "async function load(){try{const r=await fetch('list');const j=await r.json();const el=$('list');if(!j.files||!j.files.length){el.className='empty';el.textContent='还没有文件';return}el.className='';el.innerHTML='';j.files.slice().reverse().forEach(f=>{const d=document.createElement('div');d.className='item';const a=document.createElement('a');a.href='file?name='+encodeURIComponent(f.name);a.textContent=f.name;const s=document.createElement('span');s.className='meta';s.textContent=fmt(f.size);d.appendChild(a);d.appendChild(s);el.appendChild(d)})}catch(e){$('list').textContent='列表加载失败'}}load();setInterval(load,4000);"
                + "</script></body></html>";
    }
}
