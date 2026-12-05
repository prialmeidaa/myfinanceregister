package paa.myfinanceregister

import com.vaadin.flow.component.dependency.StyleSheet
import com.vaadin.flow.server.PWA
import com.vaadin.flow.theme.aura.Aura
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class MyFinanceRegisterApplicationTests {
    @Test
    fun loadsAuraBeforeTheBrandStylesheet() {
        val stylesheets = MyFinanceRegisterApplication::class.java
            .getAnnotationsByType(StyleSheet::class.java)

        assertThat(stylesheets.map { it.value })
            .containsExactly(Aura.STYLESHEET, "styles.css")
        assertThat(javaClass.classLoader.getResource("META-INF/resources/styles.css"))
            .isNotNull()
    }

    @Test
    fun configuresProgressiveWebAppForMobileInstallation() {
        val pwa = requireNotNull(
            MyFinanceRegisterApplication::class.java.getAnnotation(PWA::class.java)
        )

        assertThat(pwa.name).isEqualTo("My Finance Register")
        assertThat(pwa.shortName).isEqualTo("My Finance")
        assertThat(pwa.description).isEqualTo("Controle suas finanças pessoais")
        assertThat(pwa.iconPath).isEqualTo("images/logo-192x192.png")
        assertThat(pwa.offlinePath).isEqualTo("offline.html")
        assertThat(pwa.themeColor).isEqualTo("#087F83")
        assertThat(pwa.display).isEqualTo("standalone")
        assertThat(javaClass.classLoader.getResource("static/images/logo-192x192.png"))
            .isNotNull()
    }

    @Test
    fun contextLoads() {
    }
}
