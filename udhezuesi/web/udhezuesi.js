const $ = id => document.getElementById(id)
const el = (tag, klasa = '', teksti = '') => {
  const e = document.createElement(tag)
  if (klasa) e.className = klasa
  if (teksti) e.textContent = teksti
  return e
}
let kapitulli = 0
let hapi = 0

function foto(h, meShenja = true) {
  const { w, h: lart, shenjat, konsole } = FOTOT[h.foto]
  const kutia = el('span', h.foto[1] === '-' && 'ks'.includes(h.foto[0]) ? 'foto telefon' : 'foto')
  kutia.style.setProperty('--r', w / lart)
  kutia.style.setProperty('--w', `${w * 1.25}px`)
  const img = el('img')
  img.src = `foto/${h.foto}.webp`
  img.alt = `Pamja: ${h.titulli}`
  kutia.append(img)
  if (meShenja && h.shenjat !== false) {
    shenjat.forEach(([x, y, gj, l], i) => {
      const s = el('span', konsole ? 'shenja rresht' : 'shenja')
      Object.assign(s.style, { left: `${x / w * 100}%`, top: `${y / lart * 100}%`, width: `${gj / w * 100}%`, height: `${l / lart * 100}%` })
      s.append(el('span', 'nr', String(i + (h.shenjatNga ?? 1))))
      kutia.append(s)
    })
  }
  return kutia
}
function komandat(h, meKopjim = true) {
  const kutia = el('div', 'komandat')
  for (const [nr, teksti] of h.kodi) {
    const rreshti = el('div', 'komanda')
    rreshti.append(el('span', 'nr', String(nr)), el('code', '', teksti))
    if (meKopjim && !/EMRI|NUMRI/.test(teksti)) {
      const b = el('button', 'kopjo', 'Kopjo')
      b.onclick = async () => {
        await navigator.clipboard.writeText(teksti)
        b.textContent = 'U kopjua'
        setTimeout(() => { b.textContent = 'Kopjo' }, 1500)
      }
      rreshti.append(b)
    }
    kutia.append(rreshti)
  }
  return kutia
}
const veprimet = h => h.veprimet.map((v, i) => {
  const li = el('li')
  li.append(el('span', 'nr', String(i + 1)), el('span', '', v))
  return li
})

function trego(fokus = true) {
  const k = KAPITUJT[kapitulli]
  const h = k.hapat[hapi]
  $('gjithe').hidden = true
  $('hapi').hidden = false
  ;[...$('kapitujt').children].forEach((b, i) => i === kapitulli ? b.setAttribute('aria-current', 'true') : b.removeAttribute('aria-current'))
  $('numri').textContent = `${hapi + 1} nga ${k.hapat.length}`
  $('titulli').textContent = h.titulli
  $('veprimet').replaceChildren(...veprimet(h))
  $('shenim').textContent = h.shenim ?? ''
  $('hap').hidden = !h.butoni
  if (h.butoni) $('hap').textContent = h.butoni[0]
  document.querySelector('.pamja .komandat')?.remove()
  $('zmadho').hidden = !!h.kodi
  if (h.kodi) document.querySelector('.pamja').append(komandat(h))
  else $('zmadho').replaceChildren(foto(h))
  $('para').disabled = false
  $('para').style.visibility = kapitulli + hapi ? '' : 'hidden'
  const tjetri = KAPITUJT[kapitulli + 1]
  $('pas').textContent = hapi + 1 < k.hapat.length ? 'Vazhdo' : tjetri ? `Te ${tjetri.emri}` : 'Nga fillimi'
  if (fokus) $('titulli').focus()
}
function shko(drejtimi) {
  hapi += drejtimi
  if (hapi >= KAPITUJT[kapitulli].hapat.length) {
    kapitulli = (kapitulli + 1) % KAPITUJT.length
    hapi = 0
  } else if (hapi < 0) {
    if (kapitulli) hapi = KAPITUJT[--kapitulli].hapat.length - 1
    else hapi = 0
  }
  trego()
}
function manuali() {
  $('hapi').hidden = true
  $('gjithe').hidden = false
  ;[...$('kapitujt').children].forEach(b => b.removeAttribute('aria-current'))
  if ($('lista').children.length) return
  for (const k of KAPITUJT) {
    const rreshtat = el('div', 'rreshtat')
    k.hapat.forEach((h, i) => {
      const teksti = el('div')
      const lista = el('ol')
      lista.append(...veprimet(h))
      teksti.append(el('h3', '', `${i + 1}. ${h.titulli}`), lista)
      if (h.shenim) teksti.append(el('p', 'shenim', h.shenim))
      const rreshti = el('article')
      if (h.kodi) {
        rreshti.className = 'me-kod'
        teksti.append(komandat(h, false))
        rreshti.append(teksti)
      } else rreshti.append(foto(h, false), teksti)
      rreshtat.append(rreshti)
    })
    $('lista').append(el('h2', '', k.emri), rreshtat)
  }
}

KAPITUJT.forEach((k, i) => {
  const b = el('button', '', k.emri)
  b.append(el('small', '', k.kush))
  b.onclick = () => { kapitulli = i; hapi = 0; trego() }
  $('kapitujt').append(b)
})
$('para').onclick = () => shko(-1)
$('pas').onclick = () => shko(1)
$('manuali').onclick = manuali
$('mbyll').onclick = () => trego()
$('printo').onclick = () => window.print()
$('hap').onclick = () => fetch(`/hap/${KAPITUJT[kapitulli].hapat[hapi].butoni[1]}`, { method: 'POST' })
$('zmadho').onclick = () => {
  $('madhe').firstElementChild.replaceChildren(foto(KAPITUJT[kapitulli].hapat[hapi]))
  $('madhe').showModal()
}
$('madhe').onclick = () => $('madhe').close()
addEventListener('keydown', e => {
  if ($('madhe').open || $('hapi').hidden) return
  if (e.key === 'ArrowRight') shko(1)
  if (e.key === 'ArrowLeft') shko(-1)
})
trego(false)
