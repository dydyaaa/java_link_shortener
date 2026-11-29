package com.linkshortener.cli;

import com.linkshortener.core.model.Link;
import com.linkshortener.core.service.CreateLinkResult;
import com.linkshortener.core.service.LinkService;
import com.linkshortener.core.service.exception.LinkServiceException;
import com.linkshortener.infra.storage.FileSessionStore;
import java.awt.Desktop;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public final class LinkShortenerCli {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final LinkService linkService;
    private final String baseUrl;
    private final FileSessionStore sessionStore;
    private final BufferedReader in;
    private final PrintStream out;
    private final Clock clock;

    private UUID userId;

    public LinkShortenerCli(
            LinkService linkService,
            String baseUrl,
            FileSessionStore sessionStore,
            InputStream in,
            PrintStream out,
            Clock clock) {
        this.linkService = linkService;
        this.baseUrl = baseUrl;
        this.sessionStore = sessionStore;
        this.in = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        this.out = out;
        this.clock = clock;
    }

    public void run() {
        userId = sessionStore.load().orElse(null);
        printBanner();
        try {
            while (true) {
                out.print("> ");
                String line = in.readLine();
                if (line == null) {
                    break;
                }
                if (!dispatch(line.trim())) {
                    break;
                }
            }
        } catch (Exception e) {
            out.println("Неожиданная ошибка: " + e.getMessage());
        }
        out.println("Пока!");
    }

    private boolean dispatch(String line) {
        if (line.isEmpty()) {
            return true;
        }
        String[] parts = line.split("\\s+");
        String command = parts[0].toLowerCase();
        try {
            switch (command) {
                case "create" -> handleCreate(parts);
                case "open" -> handleOpen(parts);
                case "list" -> handleList();
                case "edit" -> handleEdit(parts);
                case "delete" -> handleDelete(parts);
                case "help" -> printHelp();
                case "exit" -> {
                    return false;
                }
                default ->
                        out.println(
                                "Неизвестная команда: "
                                        + command
                                        + ". Введите help для списка команд.");
            }
        } catch (LinkServiceException | IllegalArgumentException e) {
            out.println("Ошибка: " + e.getMessage());
        }
        return true;
    }

    private void handleCreate(String[] parts) {
        if (parts.length < 2) {
            out.println("Использование: create <url> [лимит_переходов]");
            return;
        }
        String url = parts[1];
        Integer maxClicks = null;
        if (parts.length >= 3) {
            maxClicks = parsePositiveInt(parts[2], "лимит переходов");
        }
        CreateLinkResult result = linkService.createLink(userId, url, maxClicks);
        if (result.newUser()) {
            userId = result.user().id();
            sessionStore.save(userId);
            out.println("Создан ваш UUID: " + userId);
        }
        Link link = result.link();
        out.println("Короткая ссылка: " + baseUrl + link.code());
        out.println("  URL: " + link.originalUrl());
        out.println("  Лимит переходов: " + link.maxClicks());
        out.println("  Действует до: " + TIME_FORMAT.format(link.expiresAt()));
    }

    private void handleOpen(String[] parts) {
        if (parts.length < 2) {
            out.println("Использование: open <код_или_короткая_ссылка>");
            return;
        }
        String code = extractCode(parts[1]);
        String url = linkService.resolveForRedirect(code);
        openInBrowser(url);
    }

    private void handleList() {
        if (userId == null) {
            out.println("У вас пока нет ссылок. Создайте первую: create <url>");
            return;
        }
        List<Link> links = linkService.listUserLinks(userId);
        if (links.isEmpty()) {
            out.println("У вас пока нет ссылок. Создайте первую: create <url>");
            return;
        }
        out.println("Ваши ссылки (UUID: " + userId + "):");
        for (Link link : links) {
            out.println(
                    "  "
                            + baseUrl
                            + link.code()
                            + " -> "
                            + link.originalUrl()
                            + " | переходы: "
                            + link.clickCount()
                            + "/"
                            + link.maxClicks()
                            + " | до: "
                            + TIME_FORMAT.format(link.expiresAt())
                            + " | "
                            + statusOf(link));
        }
    }

    private void handleEdit(String[] parts) {
        if (userId == null) {
            out.println("Сначала создайте ссылку: create <url>");
            return;
        }
        if (parts.length < 3) {
            out.println("Использование: edit <код> <новый_лимит_переходов>");
            return;
        }
        String code = extractCode(parts[1]);
        int newMaxClicks = parsePositiveInt(parts[2], "новый лимит");
        Link link = linkService.updateMaxClicks(userId, code, newMaxClicks);
        out.println(
                "Лимит обновлён: "
                        + baseUrl
                        + link.code()
                        + " -> "
                        + link.clickCount()
                        + "/"
                        + link.maxClicks()
                        + " переходов");
    }

    private void handleDelete(String[] parts) {
        if (userId == null) {
            out.println("Сначала создайте ссылку: create <url>");
            return;
        }
        if (parts.length < 2) {
            out.println("Использование: delete <код_или_короткая_ссылка>");
            return;
        }
        String code = extractCode(parts[1]);
        linkService.deleteLink(userId, code);
        out.println("Ссылка " + baseUrl + code + " удалена.");
    }

    private String statusOf(Link link) {
        if (link.isExpired(clock.instant())) {
            return "ИСТЕКЛА";
        }
        if (!link.hasClicksLeft()) {
            return "ЛИМИТ ИСЧЕРПАН";
        }
        return "активна";
    }

    private String extractCode(String input) {
        int slash = input.lastIndexOf('/');
        return slash >= 0 ? input.substring(slash + 1) : input;
    }

    private int parsePositiveInt(String raw, String name) {
        try {
            int value = Integer.parseInt(raw);
            if (value <= 0) {
                throw new IllegalArgumentException(name + " должен быть положительным числом");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    name + " должен быть целым числом, получено: '" + raw + "'");
        }
    }

    private void openInBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
                out.println("Открываю в браузере: " + url);
            } else {
                out.println("Браузер недоступен в этой среде. Откройте вручную: " + url);
            }
        } catch (Exception e) {
            out.println(
                    "Не удалось открыть браузер ("
                            + e.getMessage()
                            + "). Откройте вручную: "
                            + url);
        }
    }

    private void printBanner() {
        out.println("=== Link Shortener ===");
        if (userId != null) {
            out.println("Ваш UUID: " + userId);
        } else {
            out.println("UUID будет создан при первой команде create.");
        }
        out.println("Введите help для списка команд.");
    }

    private void printHelp() {
        out.println(
                """
                Команды:
                  create <url> [лимит]   — сократить ссылку (лимит переходов необязателен)
                  open <код|ссылка>      — перейти по короткой ссылке (откроется браузер)
                  list                   — показать мои ссылки
                  edit <код> <лимит>     — изменить лимит переходов (только владелец)
                  delete <код|ссылка>    — удалить ссылку (только владелец)
                  help                   — эта справка
                  exit                   — выход
                Примеры:
                  create https://www.baeldung.com/java-9-http-client 5
                  open clck.ru/3DZHeG
                  edit 3DZHeG 10
                """);
    }
}
