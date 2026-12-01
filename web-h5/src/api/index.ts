import http from './http'

export const login = (body: any) => http.post<any, any>('/app/auth/login', body)
export const sendSmsCode = (phone: string) => http.get<any, any>('/app/auth/sms-code', { params: { phone } })
export const getHome = () => http.get<any, any>('/app/home')
export const getSchedules = (params: any) => http.get<any, any>('/app/schedules', { params })
export const getMyBookings = () => http.get<any, any>('/app/bookings')
export const book = (scheduleId: number) => http.post<any, any>('/app/bookings', { scheduleId })
export const cancelBooking = (id: number, reason?: string) =>
  http.post<any, any>(`/app/bookings/${id}/cancel`, { reason })
export const getCards = () => http.get<any, any>('/app/cards')
export const getCardFlows = (cardId?: number) => http.get<any, any>('/app/cards/flows', { params: { cardId } })
export const getCardTypes = () => http.get<any, any>('/app/card-types')
export const getOrders = () => http.get<any, any>('/app/orders')
export const createCardOrder = (cardTypeId: number) =>
  http.post<any, any>('/app/orders', { cardTypeId, clientToken: 'h5-' + Date.now() })
export const prepayOrder = (id: number, channel = 'WECHAT') =>
  http.post<any, any>(`/app/orders/${id}/prepay`, { channel })
export const mockPayOrder = (id: number) => http.post<any, any>(`/app/orders/${id}/mock-pay`)
export const refundOrder = (id: number, amount: number, reason: string) =>
  http.post<any, any>(`/app/orders/${id}/refund`, { amount, reason })
export const getCoupons = () => http.get<any, any>('/app/coupons')
export const receiveCoupon = (id: number) => http.post<any, any>(`/app/coupons/${id}/receive`)
export const getMessages = () => http.get<any, any>('/app/messages')
export const readMessage = (id: number) => http.put<any, any>(`/app/messages/${id}/read`)
export const getBodyTests = () => http.get<any, any>('/app/body-tests')
export const getVenues = () => http.get<any, any>('/app/venues')
export const getVenueSlots = (venueId: number, date: string) =>
  http.get<any, any>(`/app/venues/${venueId}/slots`, { params: { date } })
export const bookVenue = (venueId: number, slotIds: number[]) =>
  http.post<any, any>(`/app/venues/${venueId}/book`, { slotIds })
export const getProfile = () => http.get<any, any>('/app/profile')
export const updateProfile = (body: any) => http.put<any, any>('/app/profile', body)
export const getCoaches = () => http.get<any, any>('/app/coaches')
export const evaluate = (body: any) => http.post<any, any>('/app/evaluations', body)
