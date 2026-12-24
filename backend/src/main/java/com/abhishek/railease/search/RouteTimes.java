package com.abhishek.railease.search;

import com.abhishek.railease.train.RouteStation;

import java.time.LocalTime;
import java.util.List;

/**
 * Works out on which DAY of the journey (0, 1, 2...) the train is at each stop.
 * The route only stores clock times, so an overnight train goes 21:40 → 00:38:
 * whenever a time is earlier than the previous one, midnight has passed.
 */
final class RouteTimes {

    private final int[] arrivalDay;
    private final int[] departureDay;

    RouteTimes(List<RouteStation> route) {
        arrivalDay = new int[route.size()];
        departureDay = new int[route.size()];
        int day = 0;
        LocalTime previous = null;
        for (int i = 0; i < route.size(); i++) {
            RouteStation stop = route.get(i);
            if (stop.getArrivalTime() != null) {
                if (previous != null && stop.getArrivalTime().isBefore(previous)) day++;
                previous = stop.getArrivalTime();
            }
            arrivalDay[i] = day;
            if (stop.getDepartureTime() != null) {
                if (previous != null && stop.getDepartureTime().isBefore(previous)) day++;
                previous = stop.getDepartureTime();
            }
            departureDay[i] = day;
        }
    }

    /** sequence is 1-based, like route_station.sequence. */
    int departureDay(int sequence) {
        return departureDay[sequence - 1];
    }

    int arrivalDay(int sequence) {
        return arrivalDay[sequence - 1];
    }

    /** Minutes from departing 'from' to arriving at 'to'. */
    int minutesBetween(RouteStation from, RouteStation to) {
        int start = departureDay(from.getSequence()) * 1440 + from.getDepartureTime().toSecondOfDay() / 60;
        int end = arrivalDay(to.getSequence()) * 1440 + to.getArrivalTime().toSecondOfDay() / 60;
        return end - start;
    }
}
