package com.abhishek.railease.train;

import com.abhishek.railease.station.Station;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A JPA entity mapped to the "train" table.
 *
 * Owns two child collections: its coaches (physical) and its route (stops in order).
 */
@Entity
@Table(name = "train")
public class Train {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String number;

    @Column(nullable = false, length = 100)
    private String name;

    /**
     * One train has MANY coaches.
     *
     * mappedBy = "train"   → the Coach entity owns the foreign key (its 'train' field).
     *                        This side is just a mirror; it does NOT create a column.
     * cascade = ALL        → save/delete on a Train cascades to its coaches. So saving
     *                        a Train also saves all its coaches (and, via Coach, seats)
     *                        in one operation.
     * orphanRemoval = true → if a coach is removed from this list, delete it from the DB.
     */
    @OneToMany(mappedBy = "train", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Coach> coaches = new ArrayList<>();

    /**
     * The train's stops, always loaded in route order thanks to @OrderBy.
     * Same ownership rules as coaches: RouteStation owns the train_id column.
     */
    @OneToMany(mappedBy = "train", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequence ASC")
    private List<RouteStation> route = new ArrayList<>();

    protected Train() {
    }

    public Train(String number, String name) {
        this.number = number;
        this.name = name;
    }

    /**
     * Helper that keeps BOTH sides of the relationship in sync: adds the coach to
     * our list AND sets the coach's back-reference to this train. Always wire
     * bidirectional relationships through a helper like this to avoid bugs.
     */
    public void addCoach(Coach coach) {
        coaches.add(coach);
        coach.setTrain(this);
    }

    /** Appends a stop at the next sequence number (1, 2, 3...). */
    public void addStop(Station station, int distanceKm, LocalTime arrival, LocalTime departure) {
        RouteStation stop = new RouteStation(station, route.size() + 1, distanceKm, arrival, departure);
        route.add(stop);
        stop.setTrain(this);
    }

    public Long getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public String getName() {
        return name;
    }

    public List<Coach> getCoaches() {
        return coaches;
    }

    public List<RouteStation> getRoute() {
        return route;
    }
}
