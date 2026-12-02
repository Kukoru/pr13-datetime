package ru.edu.pr10;
import java.time.*;
import java.util.*;

public class BookingService {
    // Вариант 8: минимальная длительность бронирования
    private static final Duration MIN_DURATION = Duration.ofMinutes(45);
    private static final Duration MAX_DURATION = Duration.ofHours(8);

    private final BookingRepository repo;

    public BookingService(BookingRepository repo) {
        this.repo = Objects.requireNonNull(repo);
    }

    /** Проверка корректности интервала */
    private void validateInterval(LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Время окончания должно быть строго позже времени начала");
        }
        Duration d = Duration.between(start, end);
        if (d.compareTo(MIN_DURATION) < 0) {
            throw new IllegalArgumentException(
                "Минимальная длительность бронирования — " + MIN_DURATION.toMinutes() + " минут");
        }
        if (d.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException(
                "Максимальная длительность бронирования — " + MAX_DURATION.toHours() + " часов");
        }
        if (start.isBefore(now)) {
            throw new IllegalArgumentException("Нельзя бронировать время в прошлом относительно clockNow");
        }
    }

    /** Правило пересечения интервалов: касание границ не конфликт */
    boolean overlaps(Booking b, LocalDateTime start, LocalDateTime end) {
        return start.isBefore(b.end()) && b.start().isBefore(end);
    }

    /** Доступность комнаты на заданном интервале */
    public boolean isAvailable(String roomId, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        validateInterval(start, end, now);
        for (Booking existing : repo.findByRoom(roomId)) {
            if (overlaps(existing, start, end)) {
                return false;
            }
        }
        return true;
    }

    /** Создание бронирования или возврат конфликта */
    public Booking book(String id, String roomId, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        validateInterval(start, end, now);
        for (Booking existing : repo.findByRoom(roomId)) {
            if (overlaps(existing, start, end)) {
                return existing; // конфликт: возвращаем существующее бронирование
            }
        }
        Booking booking = new Booking(id, roomId, start, end);
        repo.save(booking);
        return booking;
    }
}