package com.codemakers.aquaplus.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.codemakers.aquaplus.ui.models.Invoice

@Composable
fun PaymentPoints(
    invoice: Invoice,
    decodeImagesSync: Boolean
) {
    val qrSize = 120.dp
    val paymentMaxHeight = 64.dp

    Row(modifier = Modifier.fillMaxWidth()) {
        if (!invoice.companyQrCode.isNullOrEmpty()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Base64Image(
                    base64String = invoice.companyQrCode,
                    contentDescription = invoice.companyName,
                    modifier = Modifier.size(qrSize),
                    decodeSync = decodeImagesSync
                )
            }
            Spacer(Modifier.width(12.dp))
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val paymentRows = remember(invoice.methodsPayment) {
                invoice.methodsPayment.orEmpty().chunked(2)
            }

            paymentRows.forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    rowItems.forEach { image ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Base64Image(
                                base64String = image.orEmpty(),
                                contentDescription = "Company Picture",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(align = Alignment.CenterVertically)
                                    .heightIn(max = paymentMaxHeight)
                                    .padding(4.dp),
                                decodeSync = decodeImagesSync
                            )
                        }
                    }

                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
