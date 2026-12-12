package com.example.parcial2.fakes

import com.example.parcial2.data.remote.BackendApiService
import com.example.parcial2.data.remote.dto.AuthResponseDto
import com.example.parcial2.data.remote.dto.CursoDetalleResponseDto
import com.example.parcial2.data.remote.dto.CursoDto
import com.example.parcial2.data.remote.dto.CursoRequestDto
import com.example.parcial2.data.remote.dto.GuardarResultadoRequestDto
import com.example.parcial2.data.remote.dto.LoginRequestDto
import com.example.parcial2.data.remote.dto.QuizPreguntasResponseDto
import com.example.parcial2.data.remote.dto.RegisterRequestDto
import com.example.parcial2.data.remote.dto.ResetPasswordRequestDto
import com.example.parcial2.data.remote.dto.ResetPasswordResponseDto
import com.example.parcial2.data.remote.dto.ResultadoQuizDto
import com.example.parcial2.data.remote.dto.UpdateUsuarioRequestDto
import com.example.parcial2.data.remote.dto.UsuarioDto
import retrofit2.Response

// Servidor "de mentira": solo login está implementado; lo demás falla si alguien lo llama
class FakeBackendApi : BackendApiService {

    // Cada prueba define qué responde el login/register (o qué error lanza)
    var onLogin: suspend (LoginRequestDto) -> AuthResponseDto = { error("onLogin no configurado") }
    var onRegister: suspend (RegisterRequestDto) -> AuthResponseDto = { error("onRegister no configurado") }
    var onResetPassword: suspend (ResetPasswordRequestDto) -> ResetPasswordResponseDto = {
        error("onResetPassword no configurado")
    }
    var onActualizarUsuario: suspend (Int, UpdateUsuarioRequestDto) -> UsuarioDto = { _, _ ->
        error("onActualizarUsuario no configurado")
    }
    var onEliminarUsuario: suspend (Int) -> Response<Unit> = {
        error("onEliminarUsuario no configurado")
    }

    // Cuántas veces se llamó al login/register/reset: sirve para comprobar que NO se llamó
    var llamadasLogin = 0
        private set
    var llamadasRegister = 0
        private set
    var llamadasResetPassword = 0
        private set

    override suspend fun login(request: LoginRequestDto): AuthResponseDto {
        llamadasLogin++
        return onLogin(request)
    }

    override suspend fun register(request: RegisterRequestDto): AuthResponseDto {
        llamadasRegister++
        return onRegister(request)
    }

    override suspend fun resetPassword(request: ResetPasswordRequestDto): ResetPasswordResponseDto {
        llamadasResetPassword++
        return onResetPassword(request)
    }
    override suspend fun obtenerCursos(): List<CursoDto> = throw NotImplementedError()
    override suspend fun obtenerCursoDetalle(cursoId: Int): CursoDetalleResponseDto = throw NotImplementedError()
    override suspend fun crearCurso(request: CursoRequestDto): CursoDto = throw NotImplementedError()
    override suspend fun actualizarCurso(cursoId: Int, request: CursoRequestDto): CursoDto = throw NotImplementedError()
    override suspend fun eliminarCurso(cursoId: Int): Response<Unit> = throw NotImplementedError()
    override suspend fun listarUsuarios(): List<UsuarioDto> = throw NotImplementedError()
    override suspend fun obtenerUsuario(usuarioId: Int): UsuarioDto = throw NotImplementedError()
    override suspend fun crearUsuario(request: RegisterRequestDto): UsuarioDto = throw NotImplementedError()
    override suspend fun actualizarUsuario(usuarioId: Int, request: UpdateUsuarioRequestDto): UsuarioDto =
        onActualizarUsuario(usuarioId, request)
    override suspend fun eliminarUsuario(usuarioId: Int): Response<Unit> =
        onEliminarUsuario(usuarioId)
    override suspend fun obtenerQuizPreguntas(quizId: Int): QuizPreguntasResponseDto = throw NotImplementedError()
    override suspend fun guardarResultado(request: GuardarResultadoRequestDto): ResultadoQuizDto = throw NotImplementedError()
    override suspend fun obtenerResultados(): List<ResultadoQuizDto> = throw NotImplementedError()
}