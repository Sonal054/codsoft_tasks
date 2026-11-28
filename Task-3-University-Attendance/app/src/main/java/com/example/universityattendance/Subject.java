package com.example.universityattendance;

public class Subject {
    private final int id;
    private final String name;
    private final int totalClasses;
    private final int attendedClasses;

    public Subject(int id, String name, int totalClasses, int attendedClasses) {
        this.id = id;
        this.name = name;
        this.totalClasses = totalClasses;
        this.attendedClasses = attendedClasses;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getTotalClasses() {
        return totalClasses;
    }

    public int getAttendedClasses() {
        return attendedClasses;
    }

    public double getPercentage() {
        if (totalClasses == 0) return 0.0;
        return (double) attendedClasses / totalClasses * 100.0;
    }

    public int getClassesNeededFor75() {
        if (totalClasses == 0) return 0;
        double currentPct = getPercentage();
        if (currentPct >= 75.0) return 0;
        int needed = (int) Math.ceil((0.75 * totalClasses - attendedClasses) / 0.25);
        return Math.max(0, needed);
    }
}
