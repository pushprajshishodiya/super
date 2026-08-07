package com.superdevice.pairing.qr

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Encodes a [PairingMessage][com.superdevice.core.security.pairing.PairingMessage]'s
 * raw bytes (already produced by `PairingMessageCodec.encode`) into a
 * scannable QR bitmap, and back. The pairing payload -- two ~91-byte
 * P-256 SPKI keys plus a device id/name/nonce -- comes out well under
 * 300 bytes, comfortably within a single QR code (version ~10 at
 * error-correction level M), so no chunking/multi-QR scheme is needed.
 */
object QrCode {

    private const val DEFAULT_SIZE_PX = 800

    fun encodeToBitmap(payload: ByteArray, sizePx: Int = DEFAULT_SIZE_PX): Bitmap {
        val text = Base64.encodeToString(payload, Base64.NO_WRAP or Base64.URL_SAFE)

        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
        )
        val bitMatrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    /** Decodes the Base64 text payload ML Kit reads from a scanned QR code back into raw pairing message bytes. */
    fun decodeFromText(text: String): ByteArray =
        Base64.decode(text, Base64.NO_WRAP or Base64.URL_SAFE)
}
