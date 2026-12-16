package id.rflihmmm.sakura.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import id.rflihmmm.sakura.data.NumberFormatStyle
import id.rflihmmm.sakura.data.SakuraCurrencyFormatter

class NominalVisualTransformation(
    private val numberFormat: NumberFormatStyle,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val dotIndex = raw.indexOf('.')
        val intPart = if (dotIndex >= 0) raw.substring(0, dotIndex) else raw
        val fracPart = if (dotIndex >= 0) raw.substring(dotIndex + 1) else null
        val groupedInt = SakuraCurrencyFormatter.groupThousands(intPart, numberFormat.thousandsSeparator)
        val transformed = if (fracPart != null) {
            "$groupedInt${numberFormat.decimalSeparator}$fracPart"
        } else {
            groupedInt
        }

        val origToTrans = IntArray(raw.length + 1)
        val transToOrig = IntArray(transformed.length + 1)
        var tIdx = 0
        for (oIdx in raw.indices) {
            while (
                tIdx < transformed.length &&
                oIdx < intPart.length &&
                transformed[tIdx] == numberFormat.thousandsSeparator
            ) {
                transToOrig[tIdx] = oIdx
                tIdx++
            }
            origToTrans[oIdx] = tIdx
            if (tIdx < transformed.length) {
                transToOrig[tIdx] = oIdx
                tIdx++
            }
        }
        origToTrans[raw.length] = transformed.length
        transToOrig[transformed.length] = raw.length

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, raw.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, transformed.length)]
            }
        }
        return TransformedText(AnnotatedString(transformed), offsetMapping)
    }
}
