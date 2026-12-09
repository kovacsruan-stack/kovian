import api from './api'
export type OperationsHome={today:Record<string,number>;students:Record<string,number>;attention:Record<string,unknown>[];expiringMemberships:Record<string,unknown>[];expiringPrograms:Record<string,unknown>[];overduePayments:Record<string,unknown>[];finance:Record<string,number>;actions:Record<string,number>}
export const getOperationsHome=async()=> (await api.get<OperationsHome>('/operations/home')).data
