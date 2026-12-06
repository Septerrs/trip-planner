// API adapters for places and itinerary items. Profile and expense history
// remain demo-only until the backend provides those endpoints.

import { api } from '../api.js'
import { mockProfile } from '../mocks/profiles.js'
import { mockExpenseHistory } from '../mocks/expense_history.js'

function normalizeItem(item) {
    return {
      ...item,
      placeId: item.place?.placeId ?? null,
      placeName: item.place?.name ?? null,
    }
  }
  
  function itemPath(tripId, itineraryId, itemNo) {
    const base = `/trips/${tripId}/itineraries/${itineraryId}/items`
    return itemNo == null ? base : `${base}/${itemNo}`
  }
  
  function itemRequest(item) {
    return {
      itemType: item.itemType,
      scheduledDate: item.scheduledDate,
      startTime: item.startTime || null,
      endTime: item.endTime || null,
      notes: item.notes || null,
      placeId: item.placeId ? Number(item.placeId) : null,
    }
  }
  
  export async function searchPlaces({
    query = '',
    cityId = '',
    placeType = '',
    categoryId = '',
    minRating = '',
    maxPrice = '',
    sort = '',
  } = {}) {
    const params = new URLSearchParams()
  
    if (cityId) params.set('cityId', cityId)
    if (placeType) params.set('type', placeType)
    if (categoryId) params.set('categoryId', categoryId)
    if (minRating) params.set('minRating', minRating)
    if (maxPrice) params.set('maxPrice', maxPrice)
    if (sort) params.set('sort', sort)
    if (query.trim()) params.set('q', query.trim())
  
    const suffix = params.size ? `?${params}` : ''
    return api(`/places${suffix}`)
  }
  
  export async function listActivities(tripId, itineraryId) {
    const items = await api(itemPath(tripId, itineraryId))
    return items.map(normalizeItem)
  }
  
  export async function createActivity(tripId, itineraryId, activity) {
    const item = await api(itemPath(tripId, itineraryId), {
      method: 'POST',
      body: itemRequest(activity),
    })
    return normalizeItem(item)
  }
  
  export async function updateActivity(tripId, itineraryId, itemNo, changes) {
    const item = await api(itemPath(tripId, itineraryId, itemNo), {
      method: 'PUT',
      body: itemRequest(changes),
    })
    return normalizeItem(item)
  }
  
  export async function deleteActivity(tripId, itineraryId, itemNo) {
    return api(itemPath(tripId, itineraryId, itemNo), {
      method: 'DELETE',
    })
  }

  function copy(value) {
    return JSON.parse(JSON.stringify(value))
  }
  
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
