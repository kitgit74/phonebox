package com.phonebox.clock;

public class WeatherData {
    public final double temperature;
    public final double tempMin;
    public final double tempMax;
    public final double windSpeedMs;
    public final int weatherCode;
    public final boolean isDay;
    public final long updatedAtMillis;

    public WeatherData(double temperature, double tempMin, double tempMax,
                       double windSpeedMs, int weatherCode, boolean isDay,
                       long updatedAtMillis) {
        this.temperature = temperature;
        this.tempMin = tempMin;
        this.tempMax = tempMax;
        this.windSpeedMs = windSpeedMs;
        this.weatherCode = weatherCode;
        this.isDay = isDay;
        this.updatedAtMillis = updatedAtMillis;
    }

    public static String describeCode(int code, boolean isDay) {
        if (code == 0) return isDay ? "Ясно" : "Ясна ніч";
        if (code == 1) return "Переважно ясно";
        if (code == 2) return "Мінлива хмарність";
        if (code == 3) return "Хмарно";
        if (code == 45 || code == 48) return "Туман";
        if (code == 51 || code == 53 || code == 55) return "Мряка";
        if (code == 56 || code == 57) return "Крижана мряка";
        if (code == 61) return "Невеликий дощ";
        if (code == 63) return "Дощ";
        if (code == 65) return "Сильний дощ";
        if (code == 66 || code == 67) return "Крижаний дощ";
        if (code == 71) return "Невеликий сніг";
        if (code == 73) return "Сніг";
        if (code == 75 || code == 77) return "Сильний сніг";
        if (code >= 80 && code <= 82) return "Злива";
        if (code == 85 || code == 86) return "Снігопад";
        if (code >= 95 && code <= 99) return "Гроза";
        return "Хмарно";
    }
}
