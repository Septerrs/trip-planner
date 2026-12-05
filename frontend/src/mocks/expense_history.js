// Demo audit timeline. These rows are illustrative and aren't database records.
export const mockExpenseHistory = [
    {
      auditId: 1,
      tripId: 3,
      expenseId: 287,
      action: 'UPDATE',
      oldAmount: 40.0,
      newAmount: 45.0,
      oldDescription: 'Dinner',
      newDescription: 'Dinner at the market',
      actorName: 'Priya Shah',
      changedAt: '2026-11-28T19:42:00',
      isDemo: true,
    },
    {
      auditId: 2,
      tripId: 3,
      expenseId: 287,
      action: 'UPDATE',
      oldAmount: 45.0,
      newAmount: 45.0,
      oldDescription: 'Dinner at the market',
      newDescription: 'Dinner',
      actorName: 'Ava Hill',
      changedAt: '2026-11-29T09:15:00',
      isDemo: true,
    },
  ]