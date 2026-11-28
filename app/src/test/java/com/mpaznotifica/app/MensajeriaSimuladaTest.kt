package com.mpaznotifica.app

import com.mpaznotifica.app.data.remote.MensajeDto
import com.mpaznotifica.app.data.remote.MensajeriaSimulada
import com.mpaznotifica.app.model.CanalDespacho
import com.mpaznotifica.app.model.EstadoEnvio
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class MensajeriaSimuladaTest : StringSpec({

    val simulador = MensajeriaSimulada()

    "un sms sin telefono queda fallido" {
        val mensaje = MensajeDto("Asunto", "Cuerpo", CanalDespacho.SMS, "a@ejemplo.cl", "")
        simulador.decidirEstado(mensaje) shouldBe EstadoEnvio.FALLIDO
    }

    "un correo sin correo queda fallido" {
        val mensaje = MensajeDto("Asunto", "Cuerpo", CanalDespacho.EMAIL, "", "+56900000001")
        simulador.decidirEstado(mensaje) shouldBe EstadoEnvio.FALLIDO
    }

    "un whatsapp con telefono queda despachado" {
        val mensaje = MensajeDto("Asunto", "Cuerpo", CanalDespacho.WHATSAPP, "", "+56900000001")
        simulador.decidirEstado(mensaje) shouldBe EstadoEnvio.DESPACHADO
    }

    "enviar devuelve el estado que decide el simulador" {
        val mensaje = MensajeDto("Asunto", "Cuerpo", CanalDespacho.EMAIL, "a@ejemplo.cl", "")
        simulador.enviar(mensaje).estado shouldBe EstadoEnvio.DESPACHADO
    }
})
