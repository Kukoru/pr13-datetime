package ru.edu.pr10;

import org.junit.jupiter.api.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class BookingServiceBoundaryTests {
    private BookingService service;
    private BookingRepository repo;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        repo = new BookingRepository();
        service = new BookingService(repo);
        now = LocalDateTime.of(2026, 1, 1, 10, 0); // фиксированное время для тестов
    }

    /** 1. Корректное значение — успех */
    @Test
    void validBookingSucceeds() {
        assertTrue(service.isAvailable("room1", now, now.plusHours(1), now));
        Booking b = service.book("id1", "room1", now, now.plusHours(1), now);
        assertNotNull(b);
        assertEquals("id1", b.id());
    }

    /** 2. Нижняя граница длительности — ровно 45 мин: успех */
    @Test
    void minDurationBoundarySuccess() {
        assertTrue(service.isAvailable("room1", now, now.plusMinutes(45), now));
        Booking b = service.book("id2", "room1", now, now.plusMinutes(45), now);
        assertNotNull(b);
        assertEquals(Duration.ofMinutes(45), b.duration());
    }

    /** 3. Ниже нижней границы — 44 мин: ошибка */
    @Test
    void belowMinDurationThrows() {
        assertThrows(IllegalArgumentException.class,
            () -> service.book("id3", "room1", now, now.plusMinutes(44), now));
    }

    /** 4. Верхняя граница длительности — ровно 8 ч: успех */
    @Test
    void maxDurationBoundarySuccess() {
        assertTrue(service.isAvailable("room1", now, now.plusHours(8), now));
        Booking b = service.book("id4", "room1", now, now.plusHours(8), now);
        assertNotNull(b);
        assertEquals(Duration.ofHours(8), b.duration());
    }

    /** 5. Выше верхней границы — 8ч 1мин: ошибка */
    @Test
    void aboveMaxDurationThrows() {
        assertThrows(IllegalArgumentException.class,
            () -> service.book("id5", "room1", now, now.plusHours(8).plusMinutes(1), now));
    }

    /** 6. Касание границ — успех (конфликта нет) */
    @Test
    void touchingBoundariesNoConflict() {
        // Существующее бронирование с 10:00 до 11:00
        repo.save(new Booking("old", "room1", now, now.plusHours(1)));
        // Новое с 11:00 до 12:00 — должно пройти
        assertTrue(service.isAvailable("room1", now.plusHours(1), now.plusHours(2), now));
        Booking b = service.book("new", "room1", now.plusHours(1), now.plusHours(2), now);
        assertNotNull(b);
    }

    /** 7. Перекрытие на секунду — конфликт */
    @Test
    void overlapByOneSecondReturnsConflict() {
        // Существующее с 10:00 до 11:00
        Booking oldBooking = new Booking("old", "room1", now, now.plusHours(1));
        repo.save(oldBooking);
        // Новое начинается на секунду раньше конца старого: 10:59:59
        Booking conflict = service.book("new", "room1",
            now.plusHours(1).minusSeconds(1), now.plusHours(2), now);
        assertSame(oldBooking, conflict); // вернуло существующее бронирование
    }
}