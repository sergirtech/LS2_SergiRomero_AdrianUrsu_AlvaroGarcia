/** Counters shown on the profile header. */
export interface ProfileStats {
  lists: number;
  followers: number;
}

/** A change of the profile counters that other components announce. */
export type ProfileStatsChange = Pick<Partial<ProfileStats>, 'followers'>;

/** Name of the window event that carries a {@link ProfileStatsChange}. */
export const PROFILE_STATS_CHANGE_EVENT = 'protube:profile-stats-change';

/**
 * Tells the profile header that a counter changed, with a window event, so it updates without a reload.
 * @param change the counters that changed
 */
export const publishProfileStatsChange = (change: ProfileStatsChange): void => {
  window.dispatchEvent(new CustomEvent(PROFILE_STATS_CHANGE_EVENT, { detail: change }));
};
