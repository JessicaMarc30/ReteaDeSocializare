package service;

import java.time.YearMonth;

/**
 * The number of friendships created in a month.
 *
 * @param month          the month
 * @param newFriendships how many friendships were created in it
 */
public record MonthStat(YearMonth month, long newFriendships) {
}