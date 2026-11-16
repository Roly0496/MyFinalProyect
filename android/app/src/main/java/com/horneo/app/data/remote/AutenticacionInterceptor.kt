package com.horneo.app.data.remote

import com.horneo.app.data.local.SesionStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

// Pasa por aquí cada petición al backend: le añade el token y vigila la respuesta.
class AutenticacionInterceptor(private val sesionStore: SesionStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        // runBlocking es aceptable aquí: OkHttp ejecuta los interceptores en un hilo de red,
        // nunca en el hilo principal, así que no congela la pantalla.
        val token = runBlocking { sesionStore.token() }
        val peticion = chain.request()
        if (token == null) {
            return chain.proceed(peticion)
        }
        val respuesta = chain.proceed(
            peticion.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        )
        // 401 con token: el servidor ya no lo acepta (ha caducado o el usuario está desactivado).
        // Se borra la sesión y MainActivity, que observa la sesión, vuelve sola al login.
        // Solo se borra si la sesión sigue siendo la misma que envió la petición: si mientras tanto
        // alguien ha vuelto a entrar, una respuesta antigua no debe cerrar la sesión nueva.
        if (respuesta.code == 401) {
            runBlocking {
                if (sesionStore.token() == token) sesionStore.borrar()
            }
        }
        return respuesta
    }
}
