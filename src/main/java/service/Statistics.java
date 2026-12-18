package service;

import java.util.List;

/**
 * The statistics report.
 *
 * @param requestsByStatus      the number of requests for each status
 * @param newFriendshipsByMonth the number of new friendships for each month
 */
public record Statistics(List<RequestStatusStat> requestsByStatus,
                         List<MonthStat> newFriendshipsByMonth) {
}