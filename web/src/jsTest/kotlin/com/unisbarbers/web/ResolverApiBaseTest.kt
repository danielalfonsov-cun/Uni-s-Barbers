package com.unisbarbers.web

import kotlin.test.Test
import kotlin.test.assertEquals

class ResolverApiBaseTest {

    @Test
    fun enLocalhostUsaBackendLocalPorDefecto() {
        assertEquals(API_BASE, resolverApiBase("", "localhost"))
        assertEquals(API_BASE, resolverApiBase("", "127.0.0.1"))
    }

    @Test
    fun enDominioPublicoUsaBackendRenderPorDefecto() {
        assertEquals(API_BASE_NUBE, resolverApiBase("", "unis-barbers.netlify.app"))
    }

    @Test
    fun parametroQueryApiPermiteCambiarInstanciaSinRecompilar() {
        assertEquals(
            "https://uni-s-barbers.onrender.com/api/v1",
            resolverApiBase("?api=https%3A%2F%2Funi-s-barbers.onrender.com%2Fapi%2Fv1%2F", "localhost"),
        )
    }

    @Test
    fun ignoraParametroApiConEsquemaNoHttp() {
        assertEquals(API_BASE, resolverApiBase("?api=javascript:alert(1)", "localhost"))
    }
}
