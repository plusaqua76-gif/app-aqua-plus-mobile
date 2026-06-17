package com.codemakers.aquaplus.ui.models

import com.codemakers.aquaplus.domain.models.DeudaAbonoSaldo
import com.codemakers.aquaplus.domain.models.DeudaCliente
import com.codemakers.aquaplus.domain.models.EmployeeRoute
import com.codemakers.aquaplus.domain.models.SaldoCliente
import com.codemakers.aquaplus.domain.models.EmployeeRouteConfig
import com.codemakers.aquaplus.domain.models.ReadingFormData
import com.codemakers.aquaplus.ui.extensions.containsAnyOf
import com.codemakers.aquaplus.ui.extensions.roundTo2Decimals
import com.codemakers.aquaplus.ui.extensions.toCapitalCase
import com.codemakers.aquaplus.ui.extensions.toInvoiceFormat
import com.codemakers.aquaplus.ui.extensions.toLocalDate
import com.codemakers.aquaplus.ui.extensions.toTwoDigitsString
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.pow

const val CONBAS = "BAS"
const val CONSUN = "SUN"
const val CONCOM = "COM"

fun calculateConsumption(currentReading: Double, prevReading: Double, digitos: Int?): Double {
    val finalDigitos = digitos?.takeIf { it > 0 } ?: 4
    if (currentReading < prevReading) {
        val maxVal = 10.0.pow(finalDigitos.toDouble())
        return ((maxVal - prevReading) + currentReading).roundTo2Decimals()
    }
    return (currentReading - prevReading).roundTo2Decimals()
}

data class Client(
    val name: String,
    val id: String,
    val address: String,
    val city: String,
    val code: String
)

data class InvoiceMeta(
    val issueDate: LocalDate,
    val dueDate: LocalDate,
    val payType: String,
    val state: String,
)

data class MeterInfo(
    val number: String,
    val installDate: LocalDate?,
    val type: String,
    val stratum: Int,
    val nameTypeUse: String,
    val state: String,
    val registration: String,
    val average: Double,
    val nuid: Long?,
)

data class ReadingInfo(
    val prevReading: Double,
    val prevDate: LocalDate?,
    val currentReading: Double,
    val currentDate: LocalDate,
    val consumptionM3: Double,
    val lastPaymentValue: Double?,
    val lastPaymentDate: LocalDate?,
)

data class FeeSection(
    val id: Int?,
    val title: String,
    val code: String,
    val conceptos: List<ConceptDetail>?,
)

data class ConceptDetail(
    val id: Int?,
    val title: String,
    val code: String,
    val indCalcularMc: Boolean?,
    val stratumValue: StratumValueDetail?,
    val tipoUsoValue: TipoUsoDetail?,
    val value: Double?,
    val consumption: Double?,
    val valorMcValue: Double? = null,
) {

    val tarifa: Double?
        get() {
            val conceptValue = tipoUsoValue?.value ?: stratumValue?.value ?: value
            return if (indCalcularMc == true && valorMcValue != null) {
                (valorMcValue + (conceptValue ?: 0.0)).roundTo2Decimals()
            } else {
                conceptValue?.roundTo2Decimals()
            }
        }

    val consumptionTotal: Double?
        get() = if (indCalcularMc == true) consumption else null

    val total: Double
        get() {
            val total = tarifa ?: 0.0
            val factor = if (indCalcularMc == true) (consumption ?: 0.0) else 1.0
            return total * factor
        }
}

data class StratumValueDetail(
    val value: Double,
    val stratum: Int,
)

data class TipoUsoDetail(
    val value: Double,
    val id: Int,
)

data class HistoryEntry(
    val mes: String?,
    val precio: Double?,
    val consumo: Int?
)

data class Totals(
    val subtotal: Double,
    val previousBalance: Double,
    val totalToPay: Double,
)

data class Invoice(
    val companyImage: String?,
    val companyName: String,
    val companyNit: String,
    val companyAddress: String,
    val companyQrCode: String?,
    val companyFooter: String?,
    val companyFooterNote: String?,
    val methodsPayment: List<String?>? = emptyList(),
    val codInvoice: String,
    val client: Client,
    val meta: InvoiceMeta,
    val meter: MeterInfo,
    val reading: ReadingInfo,
    val fees: List<FeeSection>,
    val history: List<HistoryEntry>,
    val verificationCode: String,
    val observations: String,
    val deudaAbonoSaldo: DeudaAbonoSaldo?,
    val deudaCliente: List<DeudaCliente>?,
    val codConvenio: String?,
    val periodoFacturado: String?,
    val codigoBarrasTemplate: String? = null,
    val valorCuotaSaldo: Double = 0.0,
    val saldoCliente: List<SaldoCliente>? = null,
    val route: EmployeeRoute? = null,
) {

    val codigoBarras: String?
        get() {
            if (codigoBarrasTemplate == null) return null
            val formattedTotal = totals.totalToPay.toInvoiceFormat()
            val formattedDate = meta.dueDate.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
            return codigoBarrasTemplate.replace("{valorFactura}", formattedTotal).replace("{fechaVencimiento}", formattedDate)
        }

    val totalAmount = fees.sumOf { fee ->
        fee.conceptos?.sumOf { it.total } ?: 0.0
    }

    val historyAll: List<HistoryEntry>
        get() = history + HistoryEntry(
            mes = reading.currentDate.year.toString() + "-" + reading.currentDate.monthValue.toTwoDigitsString(),
            precio = totalAmount,
            consumo = reading.consumptionM3.toInt(),
        )

    val totals: Totals
        get() {
            val subtotal = fees.sumOf { it.conceptos?.sumOf { it.total } ?: 0.0 }
            val deuda = deudaCliente?.sumOf { it.valorCuota ?: 0.0 } ?: 0.0
            val totalRaw = (subtotal + deuda - valorCuotaSaldo).roundTo2Decimals()
            return Totals(
                subtotal = subtotal,
                previousBalance = deuda,
                totalToPay = maxOf(0.0, totalRaw),
            )
        }

    constructor(
        route: EmployeeRoute,
        config: EmployeeRouteConfig,
        data: ReadingFormData,
    ) : this(
        companyImage = config.config?.empresa?.logoEmpresa?.imagen,
        companyName = route.empresa?.nombre.orEmpty(),
        companyNit = route.empresa?.nit.orEmpty(),
        companyAddress = listOfNotNull(
            config.config?.empresa?.direccion?.corregimiento,
            config.config?.empresa?.direccion?.ciudad,
            config.config?.empresa?.direccion?.departamento
        ).filter { it.isNotBlank() }.joinToString(", "),
        companyQrCode = config.config?.empresa?.codigoQr?.imagen,
        methodsPayment = config.config?.empresa?.puntosPago?.map { it.imagen },
        codInvoice = route.codFactura.orEmpty(),
        codConvenio = route.codConvenio.orEmpty(),
        periodoFacturado = route.periodoFacturado,
        codigoBarrasTemplate = route.codigoBarras,
        companyFooter = config.config?.empresa?.piePagina,
        companyFooterNote = config.config?.empresa?.avisoFactura,
        client = Client(
            name = "${route.personaCliente?.primerNombre} ${route.personaCliente?.primerApellido}".toCapitalCase(),
            id = route.personaCliente?.numeroCedula.orEmpty(),
            address = route.personaCliente?.direccion?.descripcion ?: "-",
            city = listOfNotNull(
                route.personaCliente?.direccion?.corregimiento?.takeIf { it.isNotBlank() },
                route.personaCliente?.direccion?.ciudad,
                route.personaCliente?.direccion?.departamento
            ).joinToString(", "),
            code = route.personaCliente?.codigo?.takeIf { it.isNotBlank() } ?: "-"
        ),
        meta = InvoiceMeta(
            issueDate = LocalDate.now(),
            dueDate = config.config?.parametrosEmpresa?.diasVencida?.toIntOrNull()
                ?.let { LocalDate.now().plusDays(it.toLong()) }
                ?: LocalDate.now(),
            payType = "Pendiente",
            state = "Pendiente",
        ),
        meter = MeterInfo(
            number = data.serial ?: route.contador?.serial.orEmpty(),
            installDate = route.contador?.fechaInstalacion?.toLocalDate(),
            type = route.contador?.nombreTipoContador.orEmpty(),
            stratum = route.contador?.estrato ?: 0,
            nameTypeUse = route.contador?.nombreTipoUso.orEmpty(),
            state = config.config?.estadosMedidor?.find { it.id == data.meterStateId }?.descripcion.orEmpty(),
            registration = route.contador?.matricula.orEmpty(),
            average = route.contador?.promedioConsumo ?: 0.0,
            nuid = route.contador?.nuid ?: 0L,
        ),
        reading = ReadingInfo(
            prevReading = route.ultimaFactura?.lectura ?: 0.0,
            prevDate = route.ultimaFactura?.fecha?.toLocalDate(),
            currentReading = data.meterReading.replace(',', '.').toDoubleOrNull() ?: 0.0,
            currentDate = data.date,
            consumptionM3 = calculateConsumption(
                currentReading = data.meterReading.replace(',', '.').toDoubleOrNull() ?: 0.0,
                prevReading = route.ultimaFactura?.lectura ?: 0.0,
                digitos = route.contador?.digitos
            ),
            lastPaymentValue = route.ultimaFactura?.precio,
            lastPaymentDate = route.ultimaFactura?.fecha?.toLocalDate(),
        ),
        fees = config.config?.let { cfg ->
            val consumption = calculateConsumption(
                currentReading = data.meterReading.replace(',', '.').toDoubleOrNull() ?: 0.0,
                prevReading = route.ultimaFactura?.lectura ?: 0.0,
                digitos = route.contador?.digitos
            )
            val consumptionCodes = setOf(CONBAS, CONSUN, CONCOM)

            val initialFees = cfg.tarifasEmpresa?.mapNotNull { tarifa ->
                val idTipoTarifa = tarifa.tipoTarifa?.id ?: -1
                val tarifaContador =
                    route.contador?.tarifaContador?.find { it.idTipoTarifa == idTipoTarifa }
                if (tarifaContador?.aplica == false) {
                    return@mapNotNull null
                }

                val consuBasico = tarifa.rangoConsumo?.consuBasico?.toDoubleOrNull()?.takeIf { it > 0 } ?: Double.MAX_VALUE
                val consuComplementario = tarifa.rangoConsumo?.consuComplementario?.toDoubleOrNull()?.takeIf { it > 0 } ?: Double.MAX_VALUE

                val basicConsumption = if (consumption > 0) minOf(consumption, consuBasico) else 0.0
                val remainingAfterBasic = maxOf(0.0, consumption - basicConsumption)

                val complementaryBlockSize = maxOf(0.0, consuComplementario - consuBasico)
                val complementaryConsumption = if (remainingAfterBasic > 0) minOf(remainingAfterBasic, complementaryBlockSize) else 0.0
                
                val suntuarioConsumption = maxOf(0.0, consumption - (basicConsumption + complementaryConsumption))

                val isAseoTarifa = tarifa.tipoTarifa?.codigo?.contains("ASE") == true

                val listConceptos = tarifa.conceptos?.mapNotNull { concept ->
                    val idTipoConcepto = concept.tipoConcepto?.id ?: -1
                    val tarifaConcepto = route.contador?.tarifaConcepto?.find {
                        it.idTipoTarifa == idTipoTarifa && it.idTipoConcepto == idTipoConcepto
                    }
                    if (tarifaConcepto?.aplica == false) {
                        return@mapNotNull null
                    }

                    val isBas = concept.tipoConcepto?.codigo?.contains(CONBAS) == true
                    val isCom = concept.tipoConcepto?.codigo?.contains(CONCOM) == true
                    val isSun = concept.tipoConcepto?.codigo?.contains(CONSUN) == true
                    val isConsumptionConcept = concept.tipoConcepto?.codigo.containsAnyOf(consumptionCodes)

                    val conceptConsumption = when {
                        isBas -> basicConsumption
                        isCom -> complementaryConsumption
                        isSun -> suntuarioConsumption
                        else -> consumption
                    }

                    val isActive = if (isConsumptionConcept) {
                        conceptConsumption > 0
                    } else {
                        true
                    }

                    val valorMc = if (isActive && concept.indCalcularMc == true) {
                        tarifa.valorMc?.find { mc -> mc.tipoUso?.id == route.contador?.idTipoUso && mc.estrato == route.contador?.estrato }
                    } else null

                    val valorConcepto = if (isAseoTarifa && concept.tipoConcepto?.codigo?.contains("CAVA") == true) {
                        route.contador?.valorAforo ?: 0.0
                    } else concept.valor

                    val tipoUsoObj = concept.tiposUso?.find { it.id == route.contador?.idTipoUso }
                    val tipoUsoVal = tipoUsoObj?.valoresEstrato?.find { it.estrato == route.contador?.estrato }?.valor
                        ?: tipoUsoObj?.valor

                    val tipoUsoDetail = if (tipoUsoObj != null && tipoUsoVal != null) {
                        TipoUsoDetail(value = tipoUsoVal, id = tipoUsoObj.id ?: 0)
                    } else null

                    ConceptDetail(
                        id = concept.id,
                        title = concept.tipoConcepto?.descripcion.orEmpty(),
                        code = concept.tipoConcepto?.codigo.orEmpty(),
                        indCalcularMc = concept.indCalcularMc,
                        stratumValue = concept.valoresEstrato?.find { valueStratum -> valueStratum.estrato == route.contador?.estrato }
                            ?.let { stratum ->
                                StratumValueDetail(
                                    value = stratum.valor ?: 0.0,
                                    stratum = stratum.estrato ?: 0,
                                )
                            },
                        tipoUsoValue = tipoUsoDetail,
                        value = if (isActive) valorConcepto else 0.0,
                        consumption = if (isActive) conceptConsumption else null,
                        valorMcValue = valorMc?.valor,
                    )
                }

                if (listConceptos.isNullOrEmpty()) {
                    return@mapNotNull null
                }

                FeeSection(
                    id = tarifa.id,
                    title = tarifa.tipoTarifa?.nombre.orEmpty(),
                    code = tarifa.tipoTarifa?.codigo.orEmpty(),
                    conceptos = listConceptos
                )
            }.orEmpty()

            val subtotalWithoutAjce = initialFees.sumOf { fee ->
                fee.conceptos?.filter { it.code != "AJCE" }?.sumOf { it.total } ?: 0.0
            }
            val deuda = route.personaCliente?.deudaCliente?.sumOf { it.valorCuota ?: 0.0 } ?: 0.0
            val rawTotal = (subtotalWithoutAjce + deuda).roundTo2Decimals()
            val remainder = rawTotal.rem(100.0)
            val adjustment = if (remainder < 50.0) -remainder else (100.0 - remainder)

            initialFees.map { fee ->
                fee.copy(
                    conceptos = fee.conceptos?.map { concept ->
                        if (concept.code == "AJCE") {
                            concept.copy(value = adjustment.roundTo2Decimals())
                        } else {
                            concept
                        }
                    }
                )
            }
        }.orEmpty(),
        history = route.contador?.historicoConsumo?.mapNotNull {
            if (it.mes != null && it.precio != null && it.consumo != null) {
                HistoryEntry(
                    mes = it.mes,
                    precio = it.precio,
                    consumo = it.consumo,
                )
            } else null
        }.orEmpty(),
        verificationCode = "Pendiente",
        observations = data.observations,
        deudaAbonoSaldo = route.contador?.deudaAbonoSaldo,
        deudaCliente = route.personaCliente?.deudaCliente,
        valorCuotaSaldo = route.contador?.saldoCliente?.firstOrNull()?.valorCuota ?: 0.0,
        saldoCliente = route.contador?.saldoCliente,
        route = route,
    )
}
