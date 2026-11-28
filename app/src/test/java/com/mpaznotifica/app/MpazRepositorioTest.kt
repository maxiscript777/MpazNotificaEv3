package com.mpaznotifica.app

import com.mpaznotifica.app.data.MockData
import com.mpaznotifica.app.data.MpazRepositorio
import com.mpaznotifica.app.data.local.ApoderadoDao
import com.mpaznotifica.app.data.local.ApoderadoEntity
import com.mpaznotifica.app.data.local.ApoderadoEstudianteEntity
import com.mpaznotifica.app.data.local.AppDatabase
import com.mpaznotifica.app.data.local.ComunicacionDao
import com.mpaznotifica.app.data.local.ComunicacionEntity
import com.mpaznotifica.app.data.local.EnvioEntity
import com.mpaznotifica.app.data.local.EstudianteEntity
import com.mpaznotifica.app.data.local.EstudianteTallerEntity
import com.mpaznotifica.app.data.local.ReferenciaDao
import com.mpaznotifica.app.data.local.TallerEntity
import com.mpaznotifica.app.data.local.UsuarioDao
import com.mpaznotifica.app.data.local.UsuarioEntity
import com.mpaznotifica.app.model.CanalDespacho
import com.mpaznotifica.app.model.EstadoEnvio
import com.mpaznotifica.app.model.Perfil
import com.mpaznotifica.app.model.TipoComunicacion
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

// los dao y la base se simulan con mockk, no se usa room de verdad
private class Dobles {
    val usuarioDao = mockk<UsuarioDao>(relaxed = true)
    val referenciaDao = mockk<ReferenciaDao>(relaxed = true)
    val apoderadoDao = mockk<ApoderadoDao>(relaxed = true)
    val comunicacionDao = mockk<ComunicacionDao>(relaxed = true)

    // se crea despues de dejar listos los datos que devuelven los dao
    fun repositorio(): MpazRepositorio {
        val db = mockk<AppDatabase>()
        every { db.usuarioDao() } returns usuarioDao
        every { db.referenciaDao() } returns referenciaDao
        every { db.apoderadoDao() } returns apoderadoDao
        every { db.comunicacionDao() } returns comunicacionDao
        return MpazRepositorio(db)
    }
}

class MpazRepositorioTest : StringSpec({

    "usuarios convierte la entidad de room en el modelo" {
        val dobles = Dobles()
        every { dobles.usuarioDao.todos() } returns flowOf(
            listOf(UsuarioEntity("U1", "Inspectoria", "insp@ejemplo.cl", "clave", "INSPECTORIA_GENERAL", null))
        )
        val usuarios = dobles.repositorio().usuarios.first()
        usuarios.size shouldBe 1
        usuarios[0].nombre shouldBe "Inspectoria"
        usuarios[0].perfil shouldBe Perfil.INSPECTORIA_GENERAL
    }

    "talleres convierte la entidad de room en el modelo" {
        val dobles = Dobles()
        every { dobles.referenciaDao.talleres() } returns flowOf(listOf(TallerEntity("T1", "Taller de Robótica")))
        val talleres = dobles.repositorio().talleres.first()
        talleres.size shouldBe 1
        talleres[0].nombre shouldBe "Taller de Robótica"
    }

    "estudiantes une cada estudiante con sus talleres" {
        val dobles = Dobles()
        every { dobles.referenciaDao.estudiantes() } returns flowOf(
            listOf(EstudianteEntity("E1", "Estudiante Ficticio 1", "4° Básico A"))
        )
        every { dobles.referenciaDao.estudianteTaller() } returns flowOf(listOf(EstudianteTallerEntity("E1", "T1")))
        val estudiantes = dobles.repositorio().estudiantes.first()
        estudiantes[0].curso shouldBe "4° Básico A"
        estudiantes[0].talleresIds shouldBe listOf("T1")
    }

    "apoderados une cada apoderado con sus pupilos" {
        val dobles = Dobles()
        every { dobles.apoderadoDao.todos() } returns flowOf(
            listOf(ApoderadoEntity("AP1", "Apoderado Ficticio 1", "a1@ejemplo.cl", "+56900000001", "EMAIL"))
        )
        every { dobles.apoderadoDao.relaciones() } returns flowOf(listOf(ApoderadoEstudianteEntity("AP1", "E1")))
        val apoderados = dobles.repositorio().apoderados.first()
        apoderados[0].canalPreferente shouldBe CanalDespacho.EMAIL
        apoderados[0].pupilosIds shouldBe listOf("E1")
    }

    "comunicados convierte la entidad de room en el modelo" {
        val dobles = Dobles()
        every { dobles.comunicacionDao.todas() } returns flowOf(
            listOf(
                ComunicacionEntity(
                    id = "C1", asunto = "Reunión", cuerpo = "Se cita a reunión", tipo = "CITACION", alcance = "CURSO",
                    destinoReferencia = "4° Básico A", adjuntoPdfNombre = null, requiereFirmaFisica = false,
                    autorId = "U2", autorNombre = "Profesor", fechaHora = "2026-09-01 10:00"
                )
            )
        )
        val comunicados = dobles.repositorio().comunicados.first()
        comunicados[0].asunto shouldBe "Reunión"
        comunicados[0].tipo shouldBe TipoComunicacion.CITACION
    }

    "envios convierte la entidad de room en el modelo" {
        val dobles = Dobles()
        every { dobles.comunicacionDao.todosLosEnvios() } returns flowOf(
            listOf(EnvioEntity("EV1", "C1", "AP1", "EMAIL", "DESPACHADO"))
        )
        val envios = dobles.repositorio().envios.first()
        envios[0].canal shouldBe CanalDespacho.EMAIL
        envios[0].estado shouldBe EstadoEnvio.DESPACHADO
    }

    "actualizarCanal le pasa al dao el id y el nombre del canal" {
        val dobles = Dobles()
        dobles.repositorio().actualizarCanal("AP1", CanalDespacho.SMS)
        coVerify(exactly = 1) { dobles.apoderadoDao.actualizarCanal("AP1", "SMS") }
    }

    "registrarComunicado guarda el comunicado y sus envios una sola vez" {
        val dobles = Dobles()
        val comunicado = MockData.comunicados.first { it.id == "C1" }
        val envios = MockData.envios.filter { it.comunicacionId == "C1" }
        dobles.repositorio().registrarComunicado(comunicado, envios)
        coVerify(exactly = 1) { dobles.comunicacionDao.registrarComunicado(any(), any()) }
    }

    "cargarDatosIniciales no inserta nada si ya hay usuarios" {
        val dobles = Dobles()
        coEvery { dobles.usuarioDao.contar() } returns 2
        dobles.repositorio().cargarDatosIniciales()
        coVerify(exactly = 0) { dobles.usuarioDao.insertarTodos(any()) }
        coVerify(exactly = 0) { dobles.comunicacionDao.registrarComunicado(any(), any()) }
    }

    "cargarDatosIniciales inserta los datos de prueba si la base esta vacia" {
        val dobles = Dobles()
        coEvery { dobles.usuarioDao.contar() } returns 0
        dobles.repositorio().cargarDatosIniciales()
        coVerify(exactly = 1) { dobles.usuarioDao.insertarTodos(any()) }
        coVerify(exactly = 1) { dobles.apoderadoDao.insertarTodos(any()) }
        coVerify(exactly = MockData.comunicados.size) { dobles.comunicacionDao.registrarComunicado(any(), any()) }
    }
})
