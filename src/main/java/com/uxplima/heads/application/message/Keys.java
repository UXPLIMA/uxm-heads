package com.uxplima.heads.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    USAGE("admin.usage", "<tag:'HEADS'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'HEADS'> <body>uxmHeads <value><version>"),
    RELOADED("admin.reloaded", "<tag:'HEADS'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),

    PREVIEW_HEADER("admin.preview.header", "<tag:'HEADS'> <body>The face of <value><player><body>, as you see it:"),
    PREVIEW_ROW("admin.preview.row", "<row>"),
    REFRESHED("admin.refreshed", "<tag:'HEADS'> <body>The skin of <value><player><body> is read again."),
    WELCOME_SENT("admin.welcome-sent", "<tag:'HEADS'> <value><player><body> received the welcome."),
    NOT_ONLINE("error.not-online", "<etag:'ERROR'> <value><player><body> is not on the server."),

    WELCOME_1("welcome.line-1", "<face:1>"),
    WELCOME_2("welcome.line-2", "<face:2>  <h:'Welcome back'>"),
    WELCOME_3("welcome.line-3", "<face:3>"),
    WELCOME_4("welcome.line-4", "<face:4>  <body>Good to see you again, <value><player><body>."),
    WELCOME_5("welcome.line-5", "<face:5>  <subtext>Everything is where you left it."),
    WELCOME_6("welcome.line-6", "<face:6>  <subtext>Have fun, and be kind to other players."),
    WELCOME_7("welcome.line-7", "<face:7>"),
    WELCOME_8("welcome.line-8", "<face:8>"),
    FIRST_WELCOME_1("welcome.first.line-1", "<face:1>"),
    FIRST_WELCOME_2("welcome.first.line-2", "<face:2>  <h:'Welcome'>"),
    FIRST_WELCOME_3("welcome.first.line-3", "<face:3>"),
    FIRST_WELCOME_4("welcome.first.line-4", "<face:4>  <body>Glad to have you here, <value><player><body>."),
    FIRST_WELCOME_5("welcome.first.line-5", "<face:5>  <subtext>This is your first time on this server."),
    FIRST_WELCOME_6("welcome.first.line-6", "<face:6>  <subtext>Have fun, and be kind to other players."),
    FIRST_WELCOME_7("welcome.first.line-7", "<face:7>"),
    FIRST_WELCOME_8("welcome.first.line-8", "<face:8>"),

    LANGUAGE_CURRENT("language.current", "<tag:'HEADS'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'HEADS'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'HEADS'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'HEADS'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'HEADS'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'HEADS'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'HEADS'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'HEADS'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'HEADS'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'HEADS'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),

    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_COMMAND("command.help-command", "<value><command>"),
    COMMAND_HELP_SEPARATOR("command.help-separator", "<dim> : "),
    COMMAND_HELP_DESCRIPTION("command.help-description", "<subtext><description>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'HEADS'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it.");
    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
