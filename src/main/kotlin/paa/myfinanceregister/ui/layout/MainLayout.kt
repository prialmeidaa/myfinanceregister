package paa.myfinanceregister.ui.layout

import com.vaadin.flow.component.Component
import com.vaadin.flow.component.applayout.AppLayout
import com.vaadin.flow.component.applayout.DrawerToggle
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.html.H1
import com.vaadin.flow.component.html.Hr
import com.vaadin.flow.component.html.Image
import com.vaadin.flow.component.icon.VaadinIcon
import com.vaadin.flow.component.orderedlayout.Scroller
import com.vaadin.flow.server.auth.AnonymousAllowed
import com.vaadin.flow.spring.security.AuthenticationContext
import paa.myfinanceregister.ui.components.MainMenu

private const val DEFAULT_NAVBAR_TITLE = "My Finance Register"
private const val LOGOUT_BUTTON_LABEL = "Sair"

@AnonymousAllowed
class MainLayout(
    @field:Transient private val authenticationContext: AuthenticationContext
) : AppLayout() {
    private val pageTitle = H1(DEFAULT_NAVBAR_TITLE)

    init {
        addToNavbar(DrawerToggle(), pageTitle)
        if (authenticationContext.isAuthenticated) {
            addToNavbar(createLogoutButton().apply { style.set("margin-inline-start", "auto") })
        }
        addToDrawer(
            Image("/images/logo-192x192.png", DEFAULT_NAVBAR_TITLE).apply {
                setWidth("100px")
                setHeight("100px")
                style.set("display", "block")
                style.set("margin", "0 auto")
            },
            Hr().apply { style.set("margin-inline", "var(--vaadin-gap-m)") },
            Scroller(MainMenu())
        )
        setPrimarySection(Section.DRAWER)
    }

    private fun createLogoutButton() =
        Button(VaadinIcon.SIGN_OUT.create()) { authenticationContext.logout() }.apply {
            setAriaLabel(LOGOUT_BUTTON_LABEL)
            style.set("margin-inline-start", "auto")
        }

}
