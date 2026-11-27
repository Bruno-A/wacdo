package net.exitvert.wacdo.models;

/**
 * The state of an assignment, given a reference day.
 *
 * <p>An assignment is a period: it starts on a day, and it ends on a day, or it goes on. Its state
 * is never stored: it is derived from the two dates of the assignment and from the day it is read
 * on. The three states share the whole space, as long as the end date is not before the start
 * date.
 */
public enum AssignmentState {

    /**
     * The assignment has not started yet: the collaborator is not in post, and the assignment is
     * not part of the team of the restaurant yet.
     */
    PLANNED,

    /**
     * The assignment is running: the collaborator works on that day.
     */
    ONGOING,

    /**
     * The assignment is over: its period ended before that day.
     */
    ENDED;

}
