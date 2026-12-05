// Temporary v2 service layer.
// All functions below use demo data in browser memory.
// Replace each function's internals with the agreed backend API calls later.

import { mockPlaces } from '../mocks/places.js'
import { mockActivityTemplates } from '../mocks/activities.js'
import { mockProfile } from '../mocks/profiles.js'
import { mockExpenseHistory } from '../mocks/expense_history.js'

export const V2_DEMO_MODE = true

function copy(value) {
  return JSON.parse(JSON.stringify(value))
}

function itineraryKey(itineraryId) {
  return String(itineraryId)
}

// Activity changes stay in memory and reset when the page is refreshed.
const activitiesByItinerary = new Map()
let nextItemNo = 100

function getActivityList(itineraryId) {
  const key = itineraryKey(itineraryId)

  if (!activitiesByItinerary.has(key)) {
    const demoItems = mockActivityTemplates.map((item) => ({
      ...copy(item),
      itineraryId: Number(itineraryId),
    }))

    activitiesByItinerary.set(key, demoItems)
  }

  return activitiesByItinerary.get(key)
}

export async function searchPlaces({
  query = '',
  cityId = '',
  placeType = '',
  category = '',
} = {}) {
  const normalizedQuery = query.trim().toLowerCase()

  const results = mockPlaces.filter((place) => {
    const searchableText = [
      place.name,
      place.description,
      place.cityName,
      place.region,
      place.country,
      ...place.categories,
    ]
      .filter(Boolean)
      .join(' ')
      .toLowerCase()

    const matchesQuery =
      !normalizedQuery || searchableText.includes(normalizedQuery)

    const matchesCity =
      !cityId || place.cityId === Number(cityId)

    const matchesType =
      !placeType || place.placeType === placeType

    const matchesCategory =
      !category || place.categories.includes(category)

    return matchesQuery && matchesCity && matchesType && matchesCategory
  })

  return copy(results)
}

export async function listActivities(itineraryId) {
  return copy(getActivityList(itineraryId))
}

export async function createActivity(itineraryId, activity) {
  const created = {
    ...activity,
    itineraryId: Number(itineraryId),
    itemNo: nextItemNo++,
    isDemo: true,
  }

  getActivityList(itineraryId).push(created)
  return copy(created)
}

export async function updateActivity(itineraryId, itemNo, changes) {
  const items = getActivityList(itineraryId)
  const index = items.findIndex((item) => item.itemNo === Number(itemNo))

  if (index === -1) {
    throw new Error('Demo activity not found.')
  }

  items[index] = { ...items[index], ...changes }
  return copy(items[index])
}

export async function deleteActivity(itineraryId, itemNo) {
  const items = getActivityList(itineraryId)
  const index = items.findIndex((item) => item.itemNo === Number(itemNo))

  if (index === -1) {
    throw new Error('Demo activity not found.')
  }

  items.splice(index, 1)
  return null
}

// Profile edits stay in memory and reset when the page is refreshed.
let currentProfile = copy(mockProfile)

export async function getProfile() {
  return copy(currentProfile)
}

export async function saveProfile(changes) {
  currentProfile = {
    ...currentProfile,
    ...changes,
    firstName: String(changes.firstName ?? currentProfile.firstName).trim(),
    lastName: String(changes.lastName ?? currentProfile.lastName).trim(),
    phoneNumbers: Array.isArray(changes.phoneNumbers)
      ? changes.phoneNumbers.map((phone) => String(phone).trim()).filter(Boolean)
      : currentProfile.phoneNumbers,
    isDemo: true,
  }

  return copy(currentProfile)
}

export async function getExpenseHistory(tripId, expenseId) {
  return copy(
    mockExpenseHistory.map((entry) => ({
      ...entry,
      tripId: Number(tripId),
      expenseId: Number(expenseId),
    })),
  )
}

// Safe for the current ExpenseForm: demo place IDs must never be sent to the API.
export function getExpensePlaceId(place) {
  if (!place || place.isDemo) return null
  return place.placeId ?? null
}