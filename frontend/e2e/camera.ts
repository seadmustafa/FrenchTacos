import { writeFileSync } from 'node:fs'
import { create } from 'qrcode'

/** Shkruan një video Y4M me kodin QR në mes; Chromium e përdor si kamerë të rreme. */
export function writeCameraVideo(file: string, qrPayload: string) {
  const [width, height, scale] = [640, 480, 10]
  const { modules } = create(qrPayload, { errorCorrectionLevel: 'M' })
  const size = modules.size * scale
  const luma = Buffer.alloc(width * height, 235)
  const [left, top] = [(width - size) >> 1, (height - size) >> 1]
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      if (modules.get((y / scale) | 0, (x / scale) | 0)) luma[(top + y) * width + left + x] = 16
    }
  }
  const chroma = Buffer.alloc((width * height) / 2, 128)
  const frame = Buffer.concat([Buffer.from('FRAME\n'), luma, chroma])
  writeFileSync(file, Buffer.concat([Buffer.from(`YUV4MPEG2 W${width} H${height} F10:1 Ip A1:1 C420\n`), ...Array(10).fill(frame)]))
}
