import {useEffect,useState} from 'react'
import {Flame,ShieldCheck,Star,Trophy} from 'lucide-react'
import {Card,CardContent,CardHeader,CardTitle} from './ui/card'
import {Button} from './ui/button'
import {getGamificationChallenges,getGamificationHome,getGamificationLeaderboard,getGamificationRewards,claimGamificationReward,joinGamificationChallenge,setGamificationOptOut,type GamificationHome} from '../services/gamification.service'
type GamificationBadge={code:string;name:string;description:string;earned:boolean}
type GamificationChallenge={id:string;name:string;progress:number;targetPoints:number;joined:boolean}
type GamificationReward={id:string;name:string;description:string;claimed:boolean;available:boolean}
type GamificationRank={position:number;points?:number;total_points?:number}
export default function GamificationPanel(){
 const[h,setH]=useState<GamificationHome|null>(null);const[c,setC]=useState<GamificationChallenge[]>([]);const[l,setL]=useState<GamificationRank[]>([]);const[r,setR]=useState<GamificationReward[]>([]);const[loading,setLoading]=useState(true)
 const load=async()=>{try{const[a,b,d,e]=await Promise.all([getGamificationHome(),getGamificationChallenges(),getGamificationLeaderboard(),getGamificationRewards()]);setH(a);setC(b);setL(d);setR(e)}finally{setLoading(false)}}
 useEffect(()=>{void load()},[])
 if(loading)return <Card><CardContent className="p-6">Carregando sua evolução...</CardContent></Card>
 const p=h?.profile
 const badges=(h?.badges??[]) as unknown as GamificationBadge[]
 return <Card><CardHeader><CardTitle className="flex items-center gap-2"><Trophy className="h-5 w-5"/>Conquistas e constância</CardTitle></CardHeader><CardContent className="space-y-5">
  <div className="grid gap-3 sm:grid-cols-3"><div className="rounded-xl border p-4"><div className="text-xs text-muted-foreground">Pontos</div><div className="text-2xl font-bold">{p?.total_points??0}</div></div><div className="rounded-xl border p-4"><div className="text-xs text-muted-foreground flex gap-1"><Flame className="h-4 w-4"/>Streak</div><div className="text-2xl font-bold">{p?.current_streak??0} dias</div></div><div className="rounded-xl border p-4"><div className="text-xs text-muted-foreground flex gap-1"><Star className="h-4 w-4"/>Nível</div><div className="text-2xl font-bold">{p?.level??1}</div></div></div>
  <div><div className="mb-2 font-semibold">Badges</div><div className="grid gap-2 sm:grid-cols-2">{badges.map((b)=><div key={b.code} className={'rounded-xl border p-3 '+(b.earned?'bg-amber-50':'opacity-50')}><div className="font-semibold">{b.name}</div><div className="text-xs text-muted-foreground">{b.description}</div></div>)}</div></div>
  {c.length>0&&<div><div className="mb-2 font-semibold">Desafios</div>{c.map((x:GamificationChallenge)=><div key={x.id} className="flex items-center justify-between rounded-xl border p-3"><div><div className="font-semibold">{x.name}</div><div className="text-xs text-muted-foreground">{x.progress}/{x.targetPoints} pontos</div></div>{x.joined?<span className="text-xs font-semibold">Participando</span>:<Button size="sm" onClick={async()=>{await joinGamificationChallenge(x.id);await load()}}>Participar</Button>}</div>)}</div>}
  {r.length>0&&<div><div className="mb-2 font-semibold">Recompensas</div><div className="space-y-2">{r.map((x:GamificationReward)=><div key={x.id} className="flex items-center justify-between rounded-xl border p-3"><div><div className="font-semibold">{x.name}</div><div className="text-xs text-muted-foreground">{x.description}</div></div>{x.claimed?<span className="text-xs font-semibold">Resgatada</span>:x.available?<Button size="sm" onClick={async()=>{await claimGamificationReward(x.id);await load()}}>Resgatar</Button>:<span className="text-xs text-muted-foreground">Em progresso</span>}</div>)}</div></div>}
  <div><div className="mb-2 font-semibold">Ranking</div>{p?.opt_out?<p className="text-sm text-muted-foreground">Ranking desativado.</p>:<div className="space-y-1">{l.slice(0,5).map((x:GamificationRank)=><div key={x.position} className="flex justify-between rounded-lg bg-muted/40 px-3 py-2 text-sm"><span>#{x.position}</span><span>{x.points??x.total_points} pts</span></div>)}</div>}</div>
  <Button variant="outline" onClick={async()=>{await setGamificationOptOut(!p?.opt_out);await load()}}><ShieldCheck className="mr-2 h-4 w-4"/>{p?.opt_out?'Ativar ranking':'Ocultar do ranking'}</Button>
 </CardContent></Card>
}