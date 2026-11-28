package com.DACN1.EngMaster.Services;

import java.util.Set;

record CourseCompletion(int lessons, int totalLessons, int tests, int totalTests) {
    static CourseCompletion measure(Set<Long> lessons, Set<Long> tests,
                                    Set<Long> completedLessons, Set<Long> completedTests) {
        int lessonCount = (int) lessons.stream().filter(completedLessons::contains).count();
        int testCount = (int) tests.stream().filter(completedTests::contains).count();
        return new CourseCompletion(lessonCount, lessons.size(), testCount, tests.size());
    }

    int percent() {
        int total = totalLessons + totalTests;
        return total == 0 ? 0 : 100 * (lessons + tests) / total;
    }
}
