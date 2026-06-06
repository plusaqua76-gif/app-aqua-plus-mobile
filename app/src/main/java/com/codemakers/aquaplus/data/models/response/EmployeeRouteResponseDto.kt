package com.codemakers.aquaplus.data.models.response

import com.codemakers.aquaplus.domain.models.Contador
import com.codemakers.aquaplus.domain.models.DeudaAbonoSaldo
import com.codemakers.aquaplus.domain.models.DeudaCliente
import com.codemakers.aquaplus.domain.models.Direccion
import com.codemakers.aquaplus.domain.models.EmployeeRoute
import com.codemakers.aquaplus.domain.models.Empresa
import com.codemakers.aquaplus.domain.models.EstadoFactura
import com.codemakers.aquaplus.domain.models.HistoricoConsumo
import com.codemakers.aquaplus.domain.models.PersonaCliente
import com.codemakers.aquaplus.domain.models.SaldoCliente
import com.codemakers.aquaplus.domain.models.TarifaContador
import com.codemakers.aquaplus.domain.models.TarifaConcepto
import com.codemakers.aquaplus.domain.models.UltimaFactura
import kotlinx.serialization.Serializable

@Serializable
data class EmployeeRouteDto(
    val data: List<EmployeeRouteResponseDto>
)

@Serializable
data class EmployeeRouteResponseDto(
    val empresaClienteContador: EmpresaClienteContadorDto
)

@Serializable
data class EmpresaClienteContadorDto(
    val id: Int,
    val empresa: EmpresaDto,
    val contador: ContadorDto,
    val codFactura: String,
    val codConvenio: String?,
    val ultimaFactura: UltimaFacturaDto?,
    val personaCliente: PersonaClienteDto,
    val periodoFacturado: String?,
    val codigoBarras: String?,
    val estadoFactura: EstadoFacturaRouteDto? = null,
)

@Serializable
data class EstadoFacturaRouteDto(
    val idEstado: Int? = null,
    val codigoEstado: String? = null,
    val nombreEstado: String? = null,
)

@Serializable
data class UltimaFacturaDto(
    val fecha: String?,
    val codigo: String?,
    val precio: Double?,
    val lectura: Double?
)


@Serializable
data class EmpresaDto(
    val id: Int,
    val nit: String,
    val activo: Boolean?,
    val codigo: String,
    val nombre: String,
    val direccion: DireccionDto?,
    val logoEmpresa: GenericEmpresaDto? = null,
    val puntosPago: List<GenericEmpresaDto>? = null,
    val codigoQr: GenericEmpresaDto? = null,
    val correoEmpresa: String? = null,
    val telefonoEmpresa: String? = null,
    val piePagina: String? = null,
    val avisoFactura: String? = null,
)

@Serializable
data class ContadorDto(
    val id: Int,
    val nuid: Long?,
    val ruta: String?,
    val serial: String?,
    val digitos: Int?,
    val estrato: Int?,
    val idTipoUso: Int?,
    val matricula: String?,
    val nombreTipoUso: String?,
    val idTipoContador: Int?,
    val tarifaContador: List<TarifaContadorDto>?,
    val tarifaConcepto: List<TarifaConceptoDto>?,
    val deudaAbonoSaldo: DeudaAbonoSaldoDto,
    val promedioConsumo: Double?,
    val fechaInstalacion: String?,
    val historicoConsumo: List<HistoricoConsumoDto>?,
    val idEstadoContador: Int?,
    val lecturaProyectada: Double?,
    val nombreTipoContador: String,
    val nombreEstadoContador: String?,
    val valorAforo: Double?,
    val saldoCliente: List<SaldoClienteDto>? = null,
)

@Serializable
data class SaldoClienteDto(
    val id: Int? = null,
    val saldoTotal: Double? = null,
    val valorCuota: Double? = null,
    val numeroCuotas: Int? = null,
    val saldoAplicado: Double? = null,
    val cuotasAplicadas: Int? = null,
    val saldoDisponible: Double? = null,
    val cuotasDisponibles: Int? = null,
)

@Serializable
data class TarifaContadorDto(
    val aplica: Boolean?,
    val idTipoTarifa: Int?
)

@Serializable
data class TarifaConceptoDto(
    val aplica: Boolean?,
    val idTipoTarifa: Int?,
    val idTipoConcepto: Int?
)

@Serializable
data class DeudaClienteDto(
    val nuevoSaldo: Double?,
    val valorCuota: Double?,
    val idTipoDeuda: Int?,
    val numeroCuotas: Int?,
    val codigoTipoDeuda: String?,
    val nombreTipoDeuda: String?,
    val abonosRealizados: Int?,
    val cuotasCanceladas: Int?,
    val cuotasPendientes: Int?
)

@Serializable
data class DeudaAbonoSaldoDto(
    val deudaTotal: Double,
    val moraActual: Double,
    val abonosTotal: Double
)

@Serializable
data class HistoricoConsumoDto(
    val mes: String?,
    val consumo: Int?,
    val precio: Double?,
    val fechaLectura: String?
)


@Serializable
data class PersonaClienteDto(
    val id: Int,
    val codigo: String?,
    val direccion: DireccionDto,
    val deudaCliente: List<DeudaClienteDto>?,
    val discapacidad: Boolean?,
    val numeroCedula: String,
    val primerNombre: String,
    val segundoNombre: String?,
    val primerApellido: String,
    val segundoApellido: String?
)

@Serializable
data class DireccionDto(
    val ciudad: String?,
    val descripcion: String?,
    val departamento: String?,
    val corregimiento: String?,
)

fun DireccionDto.toDomain(): Direccion = Direccion(
    ciudad = ciudad,
    descripcion = descripcion,
    departamento = departamento,
    corregimiento = corregimiento
)

fun EmpresaClienteContadorDto.toDomain(): EmployeeRoute =
    EmployeeRoute(
        id = id,
        empresa = empresa.toDomain(),
        contador = contador.toDomain(),
        codFactura = codFactura,
        codConvenio = codConvenio,
        ultimaFactura = ultimaFactura?.toDomain(),
        personaCliente = personaCliente.toDomain(),
        periodoFacturado = periodoFacturado,
        codigoBarras = codigoBarras,
        estadoFactura = estadoFactura?.toDomain()
    )

fun EstadoFacturaRouteDto.toDomain(): EstadoFactura = EstadoFactura(
    id = idEstado,
    codigo = codigoEstado,
    nombre = nombreEstado
)

fun UltimaFacturaDto.toDomain(): UltimaFactura = UltimaFactura(
    fecha = fecha,
    codigo = codigo,
    precio = precio,
    lectura = lectura
)


fun EmpresaDto.toDomain(): Empresa = Empresa(
    id = id,
    nit = nit,
    activo = activo,
    codigo = codigo,
    nombre = nombre,
    direccion = direccion?.toDomain(),
    logoEmpresa = logoEmpresa?.toDomain(),
    puntosPago = puntosPago?.map { it.toDomain() },
    codigoQr = codigoQr?.toDomain(),
    correoEmpresa = correoEmpresa,
    telefonoEmpresa = telefonoEmpresa,
    piePagina = piePagina,
    avisoFactura = avisoFactura
)

fun ContadorDto.toDomain(): Contador = Contador(
    id = id,
    nuid = nuid,
    ruta = ruta,
    serial = serial,
    digitos = digitos,
    estrato = estrato,
    idTipoUso = idTipoUso,
    matricula = matricula,
    nombreTipoUso = nombreTipoUso,
    idTipoContador = idTipoContador,
    tarifaContador = tarifaContador?.map { it.toDomain() },
    tarifaConcepto = tarifaConcepto?.map { it.toDomain() },
    deudaAbonoSaldo = deudaAbonoSaldo.toDomain(),
    promedioConsumo = promedioConsumo,
    fechaInstalacion = fechaInstalacion,
    historicoConsumo = historicoConsumo?.map { it.toDomain() },
    idEstadoContador = idEstadoContador,
    lecturaProyectada = lecturaProyectada,
    nombreTipoContador = nombreTipoContador,
    nombreEstadoContador = nombreEstadoContador,
    valorAforo = valorAforo,
    saldoCliente = saldoCliente?.map { it.toDomain() }
)

fun SaldoClienteDto.toDomain(): SaldoCliente = SaldoCliente(
    id = id,
    saldoTotal = saldoTotal,
    valorCuota = valorCuota,
    numeroCuotas = numeroCuotas,
    saldoAplicado = saldoAplicado,
    cuotasAplicadas = cuotasAplicadas,
    saldoDisponible = saldoDisponible,
    cuotasDisponibles = cuotasDisponibles
)

fun TarifaContadorDto.toDomain(): TarifaContador = TarifaContador(
    aplica = aplica,
    idTipoTarifa = idTipoTarifa
)

fun TarifaConceptoDto.toDomain(): TarifaConcepto = TarifaConcepto(
    aplica = aplica,
    idTipoTarifa = idTipoTarifa,
    idTipoConcepto = idTipoConcepto
)

fun DeudaClienteDto.toDomain(): DeudaCliente = DeudaCliente(
    nuevoSaldo = nuevoSaldo,
    valorCuota = valorCuota,
    idTipoDeuda = idTipoDeuda,
    numeroCuotas = numeroCuotas,
    codigoTipoDeuda = codigoTipoDeuda,
    nombreTipoDeuda = nombreTipoDeuda,
    abonosRealizados = abonosRealizados,
    cuotasCanceladas = cuotasCanceladas,
    cuotasPendientes = cuotasPendientes
)

fun DeudaAbonoSaldoDto.toDomain(): DeudaAbonoSaldo = DeudaAbonoSaldo(
    deudaTotal = deudaTotal,
    moraActual = moraActual,
    abonosTotal = abonosTotal,
)

fun HistoricoConsumoDto.toDomain(): HistoricoConsumo = HistoricoConsumo(
    mes = mes,
    consumo = consumo,
    precio = precio,
    fechaLectura = fechaLectura
)


fun PersonaClienteDto.toDomain(): PersonaCliente = PersonaCliente(
    id = id,
    codigo = codigo,
    direccion = direccion.toDomain(),
    deudaCliente = deudaCliente?.map { it.toDomain() },
    discapacidad = discapacidad,
    numeroCedula = numeroCedula,
    primerNombre = primerNombre,
    segundoNombre = segundoNombre,
    primerApellido = primerApellido,
    segundoApellido = segundoApellido,
)