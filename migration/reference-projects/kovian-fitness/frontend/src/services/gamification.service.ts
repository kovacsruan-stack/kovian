import api from './api'
export type GamificationProfile={total_points:number;current_streak:number;longest_streak:number;level:number;opt_out:boolean;lastActivityDate?:string}
export type GamificationHome={profile:GamificationProfile;badges:Array<Record<string,unknown>>;recentEvents:Array<Record<string,unknown>>}
export const getGamificationHome=()=>api.get<GamificationHome>('/gamification/me').then(r=>r.data)
export const recordGamificationEvent=(eventType:string,source='APP',referenceId?:string,metadata?:Record<string,unknown>)=>api.post('/gamification/events',{eventType,source,referenceId,metadata}).then(r=>r.data)
export const setGamificationOptOut=(optOut:boolean)=>api.patch('/gamification/privacy',undefined,{params:{optOut}}).then(r=>r.data)
export const getGamificationChallenges=()=>api.get('/gamification/challenges').then(r=>r.data)
export const joinGamificationChallenge=(id:string)=>api.post('/gamification/challenges/'+id+'/join').then(r=>r.data)
export const getGamificationLeaderboard=(limit=20)=>api.get('/gamification/leaderboard',{params:{limit}}).then(r=>r.data)

export const getGamificationRewards=()=>api.get('/gamification/rewards').then(r=>r.data)
export const claimGamificationReward=(id:string)=>api.post('/gamification/rewards/'+id+'/claim').then(r=>r.data)
