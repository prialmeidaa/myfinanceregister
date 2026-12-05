package paa.myfinanceregister.ui.layout

import com.vaadin.flow.component.Component
import com.vaadin.flow.component.applayout.DrawerToggle
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.html.H1
import com.vaadin.flow.component.html.Hr
import com.vaadin.flow.component.html.Image
import com.vaadin.flow.server.auth.AnonymousAllowed
import com.vaadin.flow.spring.security.AuthenticationContext
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import paa.myfinanceregister.ui.components.MainMenu

class MainLayoutTests {
    @Test
    fun mainLayoutProvidesNavbarAndSharedDrawerMenu() {
        val layout = MainLayout(Mockito.mock(AuthenticationContext::class.java))
        val components = descendants(layout)

        assertThat(components.filterIsInstance<DrawerToggle>()).hasSize(1)
        assertThat(components.filterIsInstance<Button>().map { it.text })
            .doesNotContain("Sair")
        assertThat(components.filterIsInstance<H1>().map { it.text })
            .containsExactly("My Finance Register")
        assertThat(components.filterIsInstance<Image>().map { it.src })
            .containsExactly("/images/logo-192x192.png")
        val logo = components.filterIsInstance<Image>().single()
        assertThat(logo.width).isEqualTo("100px")
        assertThat(logo.height).isEqualTo("100px")
        assertThat(logo.element.style.get("display")).isEqualTo("block")
        assertThat(logo.element.style.get("margin")).isEqualTo("0 auto")
        assertThat(components.filterIsInstance<Hr>())
            .singleElement()
            .extracting { it.element.style.get("margin-inline") }
            .isEqualTo("var(--vaadin-gap-m)")
        assertThat(components.filterIsInstance<MainMenu>()).hasSize(1)
        assertThat(MainLayout::class.java.isAnnotationPresent(AnonymousAllowed::class.java)).isTrue()
    }

    @Test
    fun authenticatedUserCanLogOutFromNavbar() {
        val authenticationContext = Mockito.mock(AuthenticationContext::class.java)
        Mockito.`when`(authenticationContext.isAuthenticated).thenReturn(true)

        val layout = MainLayout(authenticationContext)
        val logoutButtons = descendants(layout).filterIsInstance<Button>()
            .filter { it.ariaLabel.orElse("") == "Sair" }

        assertThat(logoutButtons).hasSize(1)
        assertThat(logoutButtons.single().element.style.get("margin-inline-start")).isEqualTo("auto")
        assertThat(logoutButtons.single().icon).isNotNull()
        assertThat(logoutButtons.single().ariaLabel).contains("Sair")
        logoutButtons.single().click()

        Mockito.verify(authenticationContext).logout()
    }

    private fun descendants(component: Component): List<Component> =
        listOf(component) + component.children.toList().flatMap(::descendants)
}
