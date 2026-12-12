package com.example.parcial2.data.remote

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
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Contrato REST del microservicio Spring Boot.
 * Las rutas protegidas reciben el header Authorization automáticamente vía RetrofitClient.
 */
interface BackendApiService {

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): AuthResponseDto

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequestDto): ResetPasswordResponseDto

    @GET("api/cursos")
    suspend fun obtenerCursos(): List<CursoDto>

    @GET("api/cursos/{cursoId}")
    suspend fun obtenerCursoDetalle(@Path("cursoId") cursoId: Int): CursoDetalleResponseDto

    @POST("api/cursos")
    suspend fun crearCurso(@Body request: CursoRequestDto): CursoDto

    @PUT("api/cursos/{cursoId}")
    suspend fun actualizarCurso(
        @Path("cursoId") cursoId: Int,
        @Body request: CursoRequestDto
    ): CursoDto

    @DELETE("api/cursos/{cursoId}")
    suspend fun eliminarCurso(@Path("cursoId") cursoId: Int): Response<Unit>

    @GET("api/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>

    @GET("api/usuarios/{usuarioId}")
    suspend fun obtenerUsuario(@Path("usuarioId") usuarioId: Int): UsuarioDto

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body request: RegisterRequestDto): UsuarioDto

    @PUT("api/usuarios/{usuarioId}")
    suspend fun actualizarUsuario(
        @Path("usuarioId") usuarioId: Int,
        @Body request: UpdateUsuarioRequestDto
    ): UsuarioDto

    @DELETE("api/usuarios/{usuarioId}")
    suspend fun eliminarUsuario(@Path("usuarioId") usuarioId: Int): Response<Unit>

    @GET("api/quizzes/{quizId}/preguntas")
    suspend fun obtenerQuizPreguntas(@Path("quizId") quizId: Int): QuizPreguntasResponseDto

    @POST("api/resultados")
    suspend fun guardarResultado(@Body request: GuardarResultadoRequestDto): ResultadoQuizDto

    @GET("api/resultados")
    suspend fun obtenerResultados(): List<ResultadoQuizDto>

    companion object {
        val instancia: BackendApiService by lazy {
            RetrofitClient.backend.create(BackendApiService::class.java)
        }
    }
}
