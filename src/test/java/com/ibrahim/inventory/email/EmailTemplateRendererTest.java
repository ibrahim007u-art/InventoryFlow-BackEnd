package com.ibrahim.inventory.email;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailTemplateRendererTest {

    private final EmailTemplateRenderer renderer =
            new EmailTemplateRenderer();

    @Test
    void renderShouldCreateProfessionalEmailHtml() {
        EmailTemplateModel model =
                new EmailTemplateModel(
                        "Complete your secure setup",
                        "Account invitation",
                        "Create your InventoryFlow password",
                        "Muhammed Ibrahim",
                        List.of(
                                "You have been invited to join a Shop.",
                                "Create your password using the secure link."
                        ),
                        List.of(
                                new EmailDetail(
                                        "Shop",
                                        "Ibrahim Stores"
                                ),
                                new EmailDetail(
                                        "Role",
                                        "ADMIN"
                                )
                        ),
                        new EmailAction(
                                "Accept invitation",
                                "https://example.com/team-invitation?token=abc"
                        ),
                        "This invitation can be used only once.",
                        "InventoryFlow Team Management"
                );

        String html =
                renderer.render(model);

        assertTrue(
                html.contains(
                        "<!DOCTYPE html>"
                )
        );

        assertTrue(
                html.contains(
                        "InventoryFlow"
                )
        );

        assertTrue(
                html.contains(
                        "Muhammed Ibrahim"
                )
        );

        assertTrue(
                html.contains(
                        "Ibrahim Stores"
                )
        );

        assertTrue(
                html.contains(
                        "Accept invitation"
                )
        );

        assertTrue(
                html.contains(
                        "https://example.com/team-invitation?token=abc"
                )
        );

        assertTrue(
                html.contains(
                        "This invitation can be used only once."
                )
        );
    }

    @Test
    void renderShouldEscapeUntrustedDynamicValues() {
        EmailTemplateModel model =
                new EmailTemplateModel(
                        "<script>alert('preview')</script>",
                        "<b>Security</b>",
                        "<script>alert('heading')</script>",
                        "Ibrahim <Admin>",
                        List.of(
                                "<img src=x onerror=alert(1)>"
                        ),
                        List.of(
                                new EmailDetail(
                                        "Shop <name>",
                                        "\"Dangerous\" & Shop"
                                )
                        ),
                        new EmailAction(
                                "Open <account>",
                                "https://example.com/login?next=\"dashboard\"&source=email"
                        ),
                        "<script>alert('notice')</script>",
                        "InventoryFlow <Security>"
                );

        String html =
                renderer.render(model);

        assertFalse(
                html.contains(
                        "<script>alert('heading')</script>"
                )
        );

        assertFalse(
                html.contains(
                        "<img src=x onerror=alert(1)>"
                )
        );

        assertTrue(
                html.contains(
                        "&lt;script&gt;alert(&#39;heading&#39;)&lt;/script&gt;"
                )
        );

        assertTrue(
                html.contains(
                        "Ibrahim &lt;Admin&gt;"
                )
        );

        assertTrue(
                html.contains(
                        "&quot;Dangerous&quot; &amp; Shop"
                )
        );

        assertTrue(
                html.contains(
                        "next=&quot;dashboard&quot;&amp;source=email"
                )
        );
    }

    @Test
    void renderShouldSupportEmailWithoutActionOrDetails() {
        EmailTemplateModel model =
                new EmailTemplateModel(
                        "",
                        "Account update",
                        "Your account was deactivated",
                        "Ibrahim",
                        List.of(
                                "You cannot sign in until your account is reactivated."
                        ),
                        List.of(),
                        null,
                        "",
                        "InventoryFlow Team Management"
                );

        String html =
                renderer.render(model);

        assertTrue(
                html.contains(
                        "Your account was deactivated"
                )
        );

        assertFalse(
                html.contains(
                        "If the button does not work"
                )
        );

        assertFalse(
                html.contains(
                        "Important:"
                )
        );
    }

    @Test
    void renderShouldRejectNullModel() {
        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> renderer.render(null)
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Email template model is required"
                        )
        );
    }
}