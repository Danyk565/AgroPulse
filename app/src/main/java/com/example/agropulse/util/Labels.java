package com.example.agropulse.util;

/** Перевод серверных кодов (роли, действия аудита) в подписи для интерфейса. */
public final class Labels {

    private Labels() {
    }

    public static String roleRu(String code) {
        return "ADMIN".equalsIgnoreCase(code) ? "Администратор" : "Агроном";
    }

    public static String roleCode(String ru) {
        return ru != null && ru.trim().toLowerCase().startsWith("админ") ? "ADMIN" : "AGRONOMIST";
    }

    public static String actionRu(String action) {
        if (action == null) {
            return "—";
        }
        switch (action) {
            case "LOGIN": return "Вход в систему";
            case "CREATE_USER": return "Создание пользователя";
            case "UPDATE_USER": return "Изменение пользователя";
            case "BLOCK_USER": return "Блокировка учётной записи";
            case "UNBLOCK_USER": return "Разблокировка учётной записи";
            case "RESET_PASSWORD": return "Сброс пароля";
            case "DELETE_USER": return "Удаление пользователя";
            default: return action;
        }
    }

    public static String resultRu(String result) {
        return "SUCCESS".equalsIgnoreCase(result) ? "Успешно" : "Ошибка";
    }

    public static String seasonRu(String code) {
        if (code == null) {
            return "";
        }
        switch (code.toUpperCase()) {
            case "WINTER": return "Озимая";
            case "SPRING": return "Яровая";
            default: return code;
        }
    }

    public static String seasonCode(String ru) {
        if (ru == null) {
            return null;
        }
        String t = ru.trim().toLowerCase();
        if (t.startsWith("озим")) {
            return "WINTER";
        }
        if (t.startsWith("яров")) {
            return "SPRING";
        }
        return null;
    }

    public static String operationRu(String code) {
        if (code == null) {
            return "—";
        }
        switch (code.toUpperCase()) {
            case "FERTILIZER": return "Внесение удобрений";
            case "IRRIGATION": return "Орошение";
            case "PESTICIDE": return "Обработка пестицидами";
            default: return "Другое мероприятие";
        }
    }

    public static String operationCode(String ru) {
        if (ru == null) {
            return "OTHER";
        }
        String t = ru.trim().toLowerCase();
        if (t.startsWith("внесение") || t.contains("удобр")) {
            return "FERTILIZER";
        }
        if (t.startsWith("орош") || t.contains("полив")) {
            return "IRRIGATION";
        }
        if (t.contains("пестицид") || t.startsWith("обработ")) {
            return "PESTICIDE";
        }
        return "OTHER";
    }

    public static String riskRu(String risk) {
        if (risk == null) {
            return "—";
        }
        switch (risk.toUpperCase()) {
            case "LOW": return "Низкий риск";
            case "HIGH": return "Высокий риск";
            default: return "Средний риск";
        }
    }

    /** ISO-дата 2026-06-20T03:53:10Z → "20.06.2026  03:53". */
    public static String formatDateTime(String iso) {
        if (iso == null || iso.length() < 16) {
            return iso == null ? "" : iso;
        }
        String[] d = iso.substring(0, 10).split("-");
        String time = iso.substring(11, 16);
        if (d.length != 3) {
            return iso;
        }
        return d[2] + "." + d[1] + "." + d[0] + "  " + time;
    }
}
