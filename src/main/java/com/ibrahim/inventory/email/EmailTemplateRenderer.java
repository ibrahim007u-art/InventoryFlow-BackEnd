package com.ibrahim.inventory.email;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Renders the shared responsive InventoryFlow HTML
 * email layout.
 *
 * All model values are treated as plain text and escaped
 * before being inserted into HTML.
 */
@Component
public class EmailTemplateRenderer {

    public String render(
            EmailTemplateModel model
    ) {
        if (model == null) {
            throw new IllegalArgumentException(
                    "Email template model is required"
            );
        }

        StringBuilder html =
                new StringBuilder(6000);

        html.append("""
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">

                    <title>
                """);

        html.append(
                escapeHtml(model.heading())
        );

        html.append("""
                    </title>
                </head>

                <body style="
                    margin: 0;
                    padding: 0;
                    background-color: #f4f7fb;
                    color: #172033;
                    font-family:
                        Arial,
                        Helvetica,
                        sans-serif;
                    -webkit-text-size-adjust: 100%;
                    -ms-text-size-adjust: 100%;
                ">
                """);

        appendPreviewText(
                html,
                model.previewText()
        );

        html.append("""
                    <table
                        role="presentation"
                        width="100%"
                        cellspacing="0"
                        cellpadding="0"
                        border="0"
                        style="
                            width: 100%;
                            border-collapse: collapse;
                            background-color: #f4f7fb;
                        "
                    >
                        <tr>
                            <td
                                align="center"
                                style="
                                    padding:
                                        28px 12px;
                                "
                            >
                                <table
                                    role="presentation"
                                    width="100%"
                                    cellspacing="0"
                                    cellpadding="0"
                                    border="0"
                                    style="
                                        width: 100%;
                                        max-width: 640px;
                                        border-collapse: separate;
                                        overflow: hidden;
                                        border:
                                            1px solid #e2e8f0;
                                        border-radius: 18px;
                                        background-color: #ffffff;
                                        box-shadow:
                                            0 12px 32px
                                            rgba(
                                                15,
                                                23,
                                                42,
                                                0.08
                                            );
                                    "
                                >
                """);

        appendBrandHeader(html);

        html.append("""
                                    <tr>
                                        <td
                                            style="
                                                padding:
                                                    34px
                                                    34px
                                                    18px;
                                            "
                                        >
                """);

        appendPurposeLabel(
                html,
                model.purposeLabel()
        );

        appendHeading(
                html,
                model.heading()
        );

        appendGreeting(
                html,
                model.recipientName()
        );

        appendParagraphs(
                html,
                model.paragraphs()
        );

        appendDetails(
                html,
                model.details()
        );

        appendPrimaryAction(
                html,
                model.primaryAction()
        );

        appendNotice(
                html,
                model.notice()
        );

        html.append("""
                                        </td>
                                    </tr>
                """);

        appendFooter(
                html,
                model.footerText()
        );

        html.append("""
                                </table>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """);

        return html.toString();
    }

    private void appendPreviewText(
            StringBuilder html,
            String previewText
    ) {
        if (isBlank(previewText)) {
            return;
        }

        html.append("""
                <div style="
                    display: none;
                    max-height: 0;
                    overflow: hidden;
                    opacity: 0;
                    color: transparent;
                    line-height: 1px;
                    mso-hide: all;
                ">
                """);

        html.append(
                escapeHtml(previewText)
        );

        html.append("""
                </div>
                """);
    }

    private void appendBrandHeader(
            StringBuilder html
    ) {
        html.append("""
                                    <tr>
                                        <td
                                            style="
                                                padding:
                                                    24px 30px;
                                                border-radius:
                                                    18px
                                                    18px
                                                    0
                                                    0;
                                                background-color:
                                                    #0d6efd;
                                                background-image:
                                                    linear-gradient(
                                                        135deg,
                                                        #0b3b83,
                                                        #0d6efd
                                                    );
                                                color: #ffffff;
                                            "
                                        >
                                            <table
                                                role="presentation"
                                                cellspacing="0"
                                                cellpadding="0"
                                                border="0"
                                                style="
                                                    border-collapse:
                                                        collapse;
                                                "
                                            >
                                                <tr>
                                                    <td
                                                        style="
                                                            width: 44px;
                                                            height: 44px;
                                                            border:
                                                                1px solid
                                                                rgba(
                                                                    255,
                                                                    255,
                                                                    255,
                                                                    0.30
                                                                );
                                                            border-radius:
                                                                12px;
                                                            background-color:
                                                                rgba(
                                                                    255,
                                                                    255,
                                                                    255,
                                                                    0.15
                                                                );
                                                            color: #ffffff;
                                                            font-size: 23px;
                                                            font-weight: 700;
                                                            line-height: 44px;
                                                            text-align: center;
                                                        "
                                                    >
                                                        IF
                                                    </td>

                                                    <td
                                                        style="
                                                            padding-left:
                                                                12px;
                                                        "
                                                    >
                                                        <div
                                                            style="
                                                                color:
                                                                    #ffffff;
                                                                font-size:
                                                                    20px;
                                                                font-weight:
                                                                    700;
                                                                line-height:
                                                                    1.2;
                                                            "
                                                        >
                                                            InventoryFlow
                                                        </div>

                                                        <div
                                                            style="
                                                                margin-top:
                                                                    3px;
                                                                color:
                                                                    rgba(
                                                                        255,
                                                                        255,
                                                                        255,
                                                                        0.78
                                                                    );
                                                                font-size:
                                                                    12px;
                                                                line-height:
                                                                    1.4;
                                                            "
                                                        >
                                                            Secure inventory
                                                            management
                                                        </div>
                                                    </td>
                                                </tr>
                                            </table>
                                        </td>
                                    </tr>
                """);
    }

    private void appendPurposeLabel(
            StringBuilder html,
            String purposeLabel
    ) {
        html.append("""
                <div
                    style="
                        display: inline-block;
                        margin-bottom: 14px;
                        padding: 6px 10px;
                        border:
                            1px solid #cfe2ff;
                        border-radius: 999px;
                        background-color: #eef5ff;
                        color: #0b5ed7;
                        font-size: 11px;
                        font-weight: 700;
                        letter-spacing: 0.07em;
                        line-height: 1.3;
                        text-transform: uppercase;
                    "
                >
                """);

        html.append(
                escapeHtml(purposeLabel)
        );

        html.append("""
                </div>
                """);
    }

    private void appendHeading(
            StringBuilder html,
            String heading
    ) {
        html.append("""
                <h1
                    style="
                        margin:
                            0
                            0
                            18px;
                        color: #172033;
                        font-size: 28px;
                        font-weight: 700;
                        line-height: 1.25;
                    "
                >
                """);

        html.append(
                escapeHtml(heading)
        );

        html.append("""
                </h1>
                """);
    }

    private void appendGreeting(
            StringBuilder html,
            String recipientName
    ) {
        html.append("""
                <p
                    style="
                        margin:
                            0
                            0
                            14px;
                        color: #344054;
                        font-size: 16px;
                        line-height: 1.65;
                    "
                >
                    Hello
                """);

        html.append(
                escapeHtml(recipientName)
        );

        html.append("""
                ,
                </p>
                """);
    }

    private void appendParagraphs(
            StringBuilder html,
            List<String> paragraphs
    ) {
        for (String paragraph : paragraphs) {
            html.append("""
                    <p
                        style="
                            margin:
                                0
                                0
                                14px;
                            color: #526274;
                            font-size: 15px;
                            line-height: 1.7;
                        "
                    >
                    """);

            html.append(
                    escapeHtml(paragraph)
                            .replace(
                                    "\n",
                                    "<br>"
                            )
            );

            html.append("""
                    </p>
                    """);
        }
    }

    private void appendDetails(
            StringBuilder html,
            List<EmailDetail> details
    ) {
        if (details == null
                || details.isEmpty()) {

            return;
        }

        html.append("""
                <table
                    role="presentation"
                    width="100%"
                    cellspacing="0"
                    cellpadding="0"
                    border="0"
                    style="
                        width: 100%;
                        margin:
                            22px
                            0;
                        border:
                            1px solid #e2e8f0;
                        border-radius: 12px;
                        border-collapse: separate;
                        overflow: hidden;
                        background-color: #f8fafc;
                    "
                >
                """);

        for (int index = 0;
             index < details.size();
             index++) {

            EmailDetail detail =
                    details.get(index);

            boolean last =
                    index
                            == details.size() - 1;

            html.append("""
                    <tr>
                        <td
                            style="
                                width: 38%;
                                padding:
                                    12px
                                    14px;
                                border-bottom:
                """);

            html.append(
                    last
                            ? "0"
                            : "1px solid #e2e8f0"
            );

            html.append("""
                                ;
                                color: #667085;
                                font-size: 12px;
                                font-weight: 600;
                                line-height: 1.5;
                                vertical-align: top;
                            "
                        >
                """);

            html.append(
                    escapeHtml(detail.label())
            );

            html.append("""
                        </td>

                        <td
                            style="
                                padding:
                                    12px
                                    14px;
                                border-bottom:
                """);

            html.append(
                    last
                            ? "0"
                            : "1px solid #e2e8f0"
            );

            html.append("""
                                ;
                                color: #172033;
                                font-size: 14px;
                                font-weight: 600;
                                line-height: 1.55;
                                overflow-wrap: anywhere;
                                vertical-align: top;
                            "
                        >
                """);

            html.append(
                    escapeHtml(detail.value())
                            .replace(
                                    "\n",
                                    "<br>"
                            )
            );

            html.append("""
                        </td>
                    </tr>
                    """);
        }

        html.append("""
                </table>
                """);
    }

    private void appendPrimaryAction(
            StringBuilder html,
            EmailAction action
    ) {
        if (action == null) {
            return;
        }

        String safeLabel =
                escapeHtml(action.label());

        String safeUrl =
                escapeHtml(action.url());

        html.append("""
                <table
                    role="presentation"
                    cellspacing="0"
                    cellpadding="0"
                    border="0"
                    style="
                        margin:
                            24px
                            0;
                        border-collapse: collapse;
                    "
                >
                    <tr>
                        <td
                            align="center"
                            style="
                                border-radius: 8px;
                                background-color: #0d6efd;
                            "
                        >
                            <a
                                href="
                """);

        html.append(safeUrl);

        html.append("""
                                "
                                target="_blank"
                                rel="noopener noreferrer"
                                style="
                                    display: inline-block;
                                    padding:
                                        13px
                                        21px;
                                    border:
                                        1px solid #0d6efd;
                                    border-radius: 8px;
                                    background-color: #0d6efd;
                                    color: #ffffff;
                                    font-size: 14px;
                                    font-weight: 700;
                                    line-height: 1.4;
                                    text-decoration: none;
                                "
                            >
                """);

        html.append(safeLabel);

        html.append("""
                            </a>
                        </td>
                    </tr>
                </table>

                <div
                    style="
                        margin:
                            0
                            0
                            20px;
                        color: #7b8490;
                        font-size: 11px;
                        line-height: 1.55;
                        overflow-wrap: anywhere;
                    "
                >
                    If the button does not work, copy and
                    paste this link into your browser:
                    <br>

                    <a
                        href="
                """);

        html.append(safeUrl);

        html.append("""
                        "
                        target="_blank"
                        rel="noopener noreferrer"
                        style="
                            color: #0d6efd;
                            text-decoration: underline;
                        "
                    >
                """);

        html.append(safeUrl);

        html.append("""
                    </a>
                </div>
                """);
    }

    private void appendNotice(
            StringBuilder html,
            String notice
    ) {
        if (isBlank(notice)) {
            return;
        }

        html.append("""
                <div
                    style="
                        margin-top: 20px;
                        padding: 14px 16px;
                        border:
                            1px solid #dce8ff;
                        border-radius: 10px;
                        background-color: #f5f8ff;
                        color: #526274;
                        font-size: 12px;
                        line-height: 1.6;
                    "
                >
                    <strong
                        style="
                            color: #0b5ed7;
                        "
                    >
                        Important:
                    </strong>

                    <span>
                """);

        html.append(
                escapeHtml(notice)
                        .replace(
                                "\n",
                                "<br>"
                        )
        );

        html.append("""
                    </span>
                </div>
                """);
    }

    private void appendFooter(
            StringBuilder html,
            String footerText
    ) {
        html.append("""
                                    <tr>
                                        <td
                                            style="
                                                padding:
                                                    20px
                                                    30px;
                                                border-top:
                                                    1px solid #e2e8f0;
                                                border-radius:
                                                    0
                                                    0
                                                    18px
                                                    18px;
                                                background-color:
                                                    #f8fafc;
                                                color: #7b8490;
                                                font-size: 11px;
                                                line-height: 1.6;
                                                text-align: center;
                                            "
                                        >
                                            <div>
                """);

        html.append(
                escapeHtml(footerText)
        );

        html.append("""
                                            </div>

                                            <div
                                                style="
                                                    margin-top: 5px;
                                                "
                                            >
                                                This is an automated
                                                InventoryFlow message.
                                            </div>
                                        </td>
                                    </tr>
                """);
    }

    /**
     * Escapes untrusted plain-text values before they
     * are inserted into HTML.
     */
    String escapeHtml(
            String value
    ) {
        if (value == null) {
            return "";
        }

        StringBuilder escaped =
                new StringBuilder(
                        value.length() + 16
                );

        for (int index = 0;
             index < value.length();
             index++) {

            char character =
                    value.charAt(index);

            switch (character) {
                case '&' ->
                        escaped.append("&amp;");

                case '<' ->
                        escaped.append("&lt;");

                case '>' ->
                        escaped.append("&gt;");

                case '"' ->
                        escaped.append("&quot;");

                case '\'' ->
                        escaped.append("&#39;");

                default ->
                        escaped.append(character);
            }
        }

        return escaped.toString();
    }

    private boolean isBlank(
            String value
    ) {
        return value == null
                || value.isBlank();
    }
}