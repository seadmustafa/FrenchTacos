import { toCanvas } from 'qrcode'
import { saveAs } from '../api/client'
import type { Card } from '../api/types'
import { Dialog } from '../components/Dialog'
import { useI18n } from '../i18n/context'
import { getInstallPrompt } from '../lib/hooks'

async function downloadQr(card: Card) {
  const qr = document.createElement('canvas')
  await toCanvas(qr, card.qrPayload, { width: 720, margin: 0, color: { dark: '#2A1710', light: '#FFFFFF' } })
  const image = document.createElement('canvas')
  image.width = 1000
  image.height = 1240
  const draw = image.getContext('2d')!
  draw.fillStyle = '#E85021'
  draw.fillRect(0, 0, 1000, 1240)
  draw.fillStyle = '#FFFFFF'
  draw.beginPath()
  draw.roundRect(70, 230, 860, 860, 60)
  draw.fill()
  draw.drawImage(qr, 140, 300)
  draw.fillStyle = '#FCECD1'
  draw.textAlign = 'center'
  draw.font = '90px "Bowlby One"'
  draw.fillText('FRENCH TACOS', 500, 160)
  draw.font = '60px "Bowlby One"'
  draw.fillText(card.cardCode, 500, 1180)
  image.toBlob(blob => blob && saveAs(blob, `french-tacos-${card.cardCode}.png`))
}

export function SaveCardDialog({ card, onClose }: { card: Card; onClose: () => void }) {
  const { t } = useI18n()
  const prompt = getInstallPrompt()
  return (
    <Dialog title={t.saveTitle} onClose={onClose}>
      {prompt
        ? <button className="button primary" onClick={() => void prompt.prompt()}>{t.saveInstall}</button>
        : <p className="muted">{t.saveHint}</p>}
      <button className="button dark" onClick={() => void downloadQr(card)}>{t.saveImage}</button>
      <button className="link center" onClick={onClose}>{t.close}</button>
    </Dialog>
  )
}
