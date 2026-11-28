package com.mpaznotifica.app

import com.mpaznotifica.app.data.MockData
import com.mpaznotifica.app.model.AlcanceEnvio
import com.mpaznotifica.app.model.Apoderado
import com.mpaznotifica.app.model.CanalDespacho
import com.mpaznotifica.app.model.Estudiante
import com.mpaznotifica.app.model.TipoComunicacion
import com.mpaznotifica.app.model.Usuario
import com.mpaznotifica.app.reglas.DatosReferencia
import com.mpaznotifica.app.reglas.ReglasComunicado
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class ReglasComunicadoTest : StringSpec({

    val inspectoria = MockData.usuarios.first { it.id == "U1" }
    val profesor = MockData.usuarios.first { it.id == "U2" }
    val datos = DatosReferencia(MockData.cursos, MockData.talleres, MockData.estudiantes, MockData.apoderados)

    fun validar(
        usuario: Usuario?,
        tipo: TipoComunicacion? = TipoComunicacion.PEDAGOGICA,
        alcance: AlcanceEnvio? = AlcanceEnvio.CURSO,
        destino: String? = "4° Básico A",
        asunto: String = "Asunto",
        cuerpo: String = "Cuerpo"
    ) = ReglasComunicado.validar(asunto, cuerpo, tipo, alcance, destino, usuario, datos)

    "el profesor no puede enviar a colegio completo ni a taller" {
        val alcances = ReglasComunicado.alcancesPermitidos(profesor)
        alcances shouldNotContain AlcanceEnvio.COLEGIO_COMPLETO
        alcances shouldNotContain AlcanceEnvio.TALLER
    }

    "el profesor solo ve su curso y sus apoderados" {
        ReglasComunicado.destinosPara(AlcanceEnvio.CURSO, profesor, datos) shouldBe listOf("4° Básico A")
        ReglasComunicado.destinosPara(AlcanceEnvio.APODERADO_INDIVIDUAL, profesor, datos) shouldBe
            listOf("Apoderado Ficticio 1", "Apoderado Ficticio 2")
    }

    "el profesor con destino de otro curso da error en destino" {
        val errores = validar(profesor, destino = "2° Básico A")
        errores.destino shouldBe ReglasComunicado.MSG_SOLO_CURSO
    }

    "el profesor con colegio completo da error en alcance" {
        val errores = validar(profesor, alcance = AlcanceEnvio.COLEGIO_COMPLETO, destino = null)
        errores.alcance shouldBe ReglasComunicado.MSG_SOLO_CURSO
    }

    "el profesor que envia a su curso no tiene errores" {
        validar(profesor).hayErrores shouldBe false
    }

    "el profesor no puede emitir comunicados institucionales" {
        ReglasComunicado.tiposPermitidos(profesor) shouldNotContain TipoComunicacion.INSTITUCIONAL
    }

    "el profesor con tipo institucional da error en tipo" {
        val errores = validar(profesor, tipo = TipoComunicacion.INSTITUCIONAL)
        errores.tipo shouldBe ReglasComunicado.MSG_TIPO_NO_DISPONIBLE
    }

    "inspectoria ve los cuatro alcances y todos los tipos" {
        ReglasComunicado.alcancesPermitidos(inspectoria).size shouldBe 4
        ReglasComunicado.tiposPermitidos(inspectoria).size shouldBe TipoComunicacion.entries.size
    }

    "sin sesion las listas quedan vacias" {
        ReglasComunicado.alcancesPermitidos(null).isEmpty() shouldBe true
        ReglasComunicado.tiposPermitidos(null).isEmpty() shouldBe true
    }

    "el formulario vacio marca error en cada campo" {
        val errores = ReglasComunicado.validar("", "", null, null, null, inspectoria, datos)
        errores.asunto.shouldNotBeNull()
        errores.cuerpo.shouldNotBeNull()
        errores.tipo.shouldNotBeNull()
        errores.alcance.shouldNotBeNull()
    }

    "un asunto de mas de 100 caracteres da error" {
        validar(inspectoria, asunto = "a".repeat(101)).asunto.shouldNotBeNull()
    }

    "alcance curso sin destino da error en destino" {
        validar(inspectoria, destino = null).destino.shouldNotBeNull()
    }

    "un formulario valido no tiene errores" {
        validar(inspectoria, alcance = AlcanceEnvio.COLEGIO_COMPLETO, destino = null).hayErrores shouldBe false
    }

    "el curso 4 basico A resuelve a AP1 y AP2" {
        val ids = ReglasComunicado.resolverApoderados(AlcanceEnvio.CURSO, "4° Básico A", datos).map { it.id }
        ids shouldBe listOf("AP1", "AP2")
    }

    "el taller de robotica resuelve solo a AP1" {
        val ids = ReglasComunicado.resolverApoderados(AlcanceEnvio.TALLER, "Taller de Robótica", datos).map { it.id }
        ids shouldBe listOf("AP1")
    }

    "colegio completo resuelve a todos los apoderados" {
        ReglasComunicado.resolverApoderados(AlcanceEnvio.COLEGIO_COMPLETO, null, datos).size shouldBe MockData.apoderados.size
    }

    "un apoderado con dos pupilos en el mismo curso aparece una sola vez" {
        val estudiantes = MockData.estudiantes + Estudiante("E9", "Estudiante Ficticio 9", "4° Básico A")
        val apoderados = listOf(
            Apoderado("AP9", "Apoderado Ficticio 9", "a9@ejemplo.cl", "+56900000009", CanalDespacho.EMAIL, listOf("E2", "E9"))
        )
        val otrosDatos = DatosReferencia(MockData.cursos, MockData.talleres, estudiantes, apoderados)
        ReglasComunicado.resolverApoderados(AlcanceEnvio.CURSO, "4° Básico A", otrosDatos).size shouldBe 1
    }

    "se usa el canal preferente del apoderado" {
        val ap2 = MockData.apoderados.first { it.id == "AP2" }
        ReglasComunicado.canalDe(ap2, false) shouldBe CanalDespacho.WHATSAPP
    }

    "una autorizacion con firma fisica va por correo y agrega el aviso" {
        val ap2 = MockData.apoderados.first { it.id == "AP2" }
        ReglasComunicado.canalDe(ap2, true) shouldBe CanalDespacho.EMAIL
        ReglasComunicado.cuerpoFinal("Hola", true).endsWith(ReglasComunicado.AVISO_FIRMA) shouldBe true
        ReglasComunicado.cuerpoFinal("Hola", false) shouldBe "Hola"
    }

    "no se puede elegir sms si el apoderado no tiene telefono" {
        val sinTelefono = Apoderado("AP8", "Apoderado Ficticio 8", "a8@ejemplo.cl", "", CanalDespacho.EMAIL, emptyList())
        ReglasComunicado.canalesDisponibles(sinTelefono) shouldBe listOf(CanalDespacho.EMAIL)
    }

    "el historial viene del mas reciente al mas antiguo" {
        val ids = ReglasComunicado.filtrarHistorial(MockData.comunicados, null, null, null, null).map { it.id }
        ids shouldBe listOf("C2", "C1")
    }

    "el filtro por tipo citacion deja solo C1" {
        val ids = ReglasComunicado.filtrarHistorial(MockData.comunicados, TipoComunicacion.CITACION, null, null, null).map { it.id }
        ids shouldBe listOf("C1")
    }

    "el filtro por emisor inspectoria deja solo C2" {
        val ids = ReglasComunicado.filtrarHistorial(MockData.comunicados, null, "U1", null, null).map { it.id }
        ids shouldBe listOf("C2")
    }

    "el filtro desde 2026-09-10 deja solo C2" {
        val ids = ReglasComunicado.filtrarHistorial(MockData.comunicados, null, null, "2026-09-10", null).map { it.id }
        ids shouldBe listOf("C2")
    }

    "si desde es mayor que hasta no filtra y avisa" {
        ReglasComunicado.filtrarHistorial(MockData.comunicados, null, null, "2026-09-20", "2026-09-01").size shouldBe 2
        ReglasComunicado.errorFechas("2026-09-20", "2026-09-01") shouldBe ReglasComunicado.MSG_FECHAS_INVERTIDAS
    }

    "una fecha con formato invalido se ignora y avisa" {
        ReglasComunicado.filtrarHistorial(MockData.comunicados, null, null, "10/09/2026", null).size shouldBe 2
        ReglasComunicado.errorFechas("10/09/2026", null) shouldBe ReglasComunicado.MSG_FORMATO_FECHA
    }
})
