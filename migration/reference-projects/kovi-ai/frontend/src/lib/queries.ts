import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ensureLocalSession, getAgents, getApprovals, getAudit, getAutonomousRuns, getConversation, getConversations, getDevTasks, getProjects, getHealth, getCosts, getProviderHealth, getApiKeys, sendChat, type Agent, type Approval, type AutonomousRun, type DevTask, type Project, type ChatMessage } from './api'

export const koviQueryKeys = {
  health: ['kovi', 'health'] as const,
  agents: ['kovi', 'agents'] as const,
  projects: ['kovi', 'projects'] as const,
  audit: ['kovi', 'audit'] as const,
  costs: (days: number) => ['kovi', 'costs', days] as const,
  conversations: ['kovi', 'conversations'] as const,
  conversation: (id: string) => ['kovi', 'conversation', id] as const,
  development: ['kovi', 'development'] as const,
}

export function useKoviHealth() { return useQuery({ queryKey: koviQueryKeys.health, queryFn: async () => { await ensureLocalSession(); return getHealth() }, staleTime: 10_000 }) }
export function useKoviAgents() { return useQuery({ queryKey: koviQueryKeys.agents, queryFn: async () => { await ensureLocalSession(); return getAgents() }, staleTime: 30_000 }) }
export function useKoviProjects() { return useQuery({ queryKey: koviQueryKeys.projects, queryFn: async () => { await ensureLocalSession(); return getProjects() }, staleTime: 15_000 }) }
export function useKoviAudit() { return useQuery({ queryKey: koviQueryKeys.audit, queryFn: async () => { await ensureLocalSession(); return getAudit() }, staleTime: 10_000 }) }
export function useKoviApiKeys() { return useQuery({ queryKey: ['kovi', 'api-keys'], queryFn: async () => { await ensureLocalSession(); return getApiKeys() }, staleTime: 30_000 }) }
export function useKoviProviderHealth() { return useQuery({ queryKey: ['kovi', 'provider-health'], queryFn: async () => { await ensureLocalSession(); return getProviderHealth() }, staleTime: 10_000 }) }
export function useKoviCosts(days = 30) { return useQuery({ queryKey: koviQueryKeys.costs(days), queryFn: async () => { await ensureLocalSession(); return getCosts(days) }, staleTime: 30_000 }) }
export function useKoviConversations() { return useQuery({ queryKey: koviQueryKeys.conversations, queryFn: async () => { await ensureLocalSession(); return getConversations() }, staleTime: 10_000 }) }
export function useKoviConversation(id: string | null) {
  return useQuery({ queryKey: id ? koviQueryKeys.conversation(id) : ['kovi', 'conversation', 'empty'], queryFn: async () => { await ensureLocalSession(); return getConversation(id!) }, enabled: Boolean(id), staleTime: 60_000 })
}
export function useSendChat() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ messages, conversationId, agentId }: { messages: ChatMessage[]; conversationId: string; agentId?: string }) => sendChat(messages, conversationId, agentId),
    onSuccess: async () => { await queryClient.invalidateQueries({ queryKey: koviQueryKeys.conversations }) },
  })
}
export function useKoviDevelopment() {
  return useQuery({
    queryKey: koviQueryKeys.development,
    queryFn: async () => {
      await ensureLocalSession()
      const results = await Promise.allSettled([getAgents(), getDevTasks(), getAutonomousRuns(), getProjects(), getApprovals()])
      const agents: Agent[] = results[0].status === 'fulfilled' ? results[0].value : []
      const tasks: DevTask[] = results[1].status === 'fulfilled' ? results[1].value : []
      const runs: AutonomousRun[] = results[2].status === 'fulfilled' ? results[2].value : []
      const projects: Project[] = results[3].status === 'fulfilled' ? results[3].value : []
      const approvals: Approval[] = results[4].status === 'fulfilled' ? results[4].value : []
      const partialFailure = results.some(result => result.status === 'rejected')
      return { agents, tasks, runs, projects, approvals, partialFailure }
    },
    staleTime: 10_000,
  })
}

export function useKoviProjectMutation<T>(mutationFn: () => Promise<T>) {
  const queryClient = useQueryClient()
  return useMutation({ mutationFn, onSuccess: async () => { await queryClient.invalidateQueries({ queryKey: koviQueryKeys.projects }); await queryClient.invalidateQueries({ queryKey: koviQueryKeys.audit }) } })
}

export function useKoviDevelopmentMutation<TArgs, TResult>(mutationFn: (args: TArgs) => Promise<TResult>) {
  const queryClient = useQueryClient()
  return useMutation({ mutationFn, onSuccess: async () => { await queryClient.invalidateQueries({ queryKey: koviQueryKeys.development }); await queryClient.invalidateQueries({ queryKey: koviQueryKeys.projects }); await queryClient.invalidateQueries({ queryKey: koviQueryKeys.audit }) } })
}
