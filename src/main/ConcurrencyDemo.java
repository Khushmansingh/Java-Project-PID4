package main;

import concurrency.VenueSlotManager;
import model.PointsEntry;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicInteger;

public class ConcurrencyDemo {
    public static void main(String[] args) throws InterruptedException {
        VenueSlotManager manager = new VenueSlotManager();
        AtomicInteger successfulBookings = new AtomicInteger();
        Thread[] bookingThreads = new Thread[5];

        for (int i = 0; i < bookingThreads.length; i++) {
            Runnable bookingTask = new BookingTask(manager, successfulBookings);
            bookingThreads[i] = new Thread(bookingTask, "Booker-" + (i + 1));
            bookingThreads[i].start();
        }

        for (Thread thread : bookingThreads) {
            thread.join();
        }
        if (successfulBookings.get() != 1) {
            throw new AssertionError("Exactly one booking must succeed.");
        }

        PointsEntry sharedEntry = new PointsEntry("T01");
        Thread[] scoreThreads = new Thread[5];
        for (int i = 0; i < scoreThreads.length; i++) {
            Runnable scoreTask = new ScoreTask(sharedEntry);
            scoreThreads[i] = new Thread(scoreTask);
            scoreThreads[i].start();
        }

        for (Thread thread : scoreThreads) {
            thread.join();
        }
        if (sharedEntry.getPlayed() != 500 || sharedEntry.getPoints() != 1500) {
            throw new AssertionError("Synchronized points update lost a result.");
        }

        Thread sleeper = new Thread(new SleepTask(), "InterruptDemo");
        sleeper.start();
        Thread.sleep(20);
        sleeper.interrupt();
        sleeper.join();

        System.out.println("Concurrency demo passed: 1 venue booking and "
                + sharedEntry.getPlayed() + " synchronized point updates.");
    }

    private static class BookingTask implements Runnable {
        private final VenueSlotManager manager;
        private final AtomicInteger successfulBookings;

        private BookingTask(VenueSlotManager manager, AtomicInteger successfulBookings) {
            this.manager = manager;
            this.successfulBookings = successfulBookings;
        }

        @Override
        public void run() {
            boolean booked = manager.tryBook("V01", LocalDate.of(2026, 12, 1),
                    LocalTime.of(18, 0));
            if (booked) {
                successfulBookings.incrementAndGet();
                System.out.println(Thread.currentThread().getName() + " booked the slot.");
            } else {
                System.out.println(Thread.currentThread().getName()
                        + " could not book the slot.");
            }
        }
    }

    private static class ScoreTask implements Runnable {
        private final PointsEntry sharedEntry;

        private ScoreTask(PointsEntry sharedEntry) {
            this.sharedEntry = sharedEntry;
        }

        @Override
        public void run() {
            for (int i = 0; i < 100; i++) {
                sharedEntry.recordResult(true, false, 3, 1);
            }
        }
    }

    private static class SleepTask implements Runnable {
        @Override
        public void run() {
            try {
                Thread.sleep(5000);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                System.out.println("Sleeper noticed interrupt and restored its interrupt flag.");
            }
        }
    }
}
