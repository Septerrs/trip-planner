// Demo activities shown for any itinerary stop in the mock UI.
// itemNo values here are temporary UI IDs, not database IDs.
export const mockActivityTemplates = [
    {
      itemNo: 1,
      itemType: 'sightseeing',
      scheduledDate: '2026-12-21',
      startTime: '10:00:00',
      endTime: '12:00:00',
      notes: 'Explore the old town.',
      placeId: null,
      placeName: null,
      isDemo: true,
    },
    {
      itemNo: 2,
      itemType: 'meal',
      scheduledDate: '2026-12-21',
      startTime: '19:00:00',
      endTime: '20:30:00',
      notes: 'Dinner reservation.',
      placeId: 9901,
      placeName: 'Harbor Table',
      isDemo: true,
    },
  ]