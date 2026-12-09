import { useEffect, useMemo, useState, type ComponentType, type SVGProps } from 'react'
import { Activity, BellRing, Bot, Palette, CheckCircle2, BarChart3, BriefcaseBusiness, Bell, MessageSquare, Zap, HeartPulse, CalendarDays, ChevronDown, CreditCard, DollarSign, FileText, LogOut, Menu, Settings2, Target, User2, BookOpen, Users2, Utensils, Wallet, X, MoreHorizontal } from 'lucide-react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { useAuthStore } from '../store/useAuthStore'
import LanguageSwitcher from '../components/LanguageSwitcher'
import BrandMark from '../components/BrandMark'
import { useTheme } from '../contexts/ThemeContext'
import type { RoleName } from '../types/user.types'
import { getBusinessUnits, type BusinessUnit } from '../services/business-unit.service'
import { KOVIAN_BRAND, getPlatformDisplayName } from '../config/kovian-brand'

type NavItem={to:string;label:string;icon:ComponentType<SVGProps<SVGSVGElement>>;roles?:RoleName[]}
type NavGroup={label:string;items:NavItem[]}

const knownDisplayNames:Record<string,string>={'ruannpersonal@gmail.com':'Ruan Kovacs'}

const MainLayout=()=>{
  const {brand}=useTheme()
  const [businessUnits,setBusinessUnits]=useState<BusinessUnit[]>([])
  const [activeUnit,setActiveUnit]=useState('')
  const [isMobileMenuOpen,setIsMobileMenuOpen]=useState(false)
  const [openGroups,setOpenGroups]=useState<Record<string,boolean>>({})
  const [showSecondary,setShowSecondary]=useState(false)
  const navigate=useNavigate()
  const location=useLocation()
  const logout=useAuthStore(s=>s.logout)
  const user=useAuthStore(s=>s.user)
  const roles=useAuthStore(s=>s.roles)
  const {t}=useTranslation(['navigation','common'])

  const primaryRole=roles[0]
  const isClient=primaryRole==='CLIENT'
  const isTrainer=primaryRole==='TRAINER'
  const isAdmin=primaryRole==='ADMIN'

  useEffect(()=>{
    const h=(e:KeyboardEvent)=>{if(e.key==='Escape')setIsMobileMenuOpen(false)}
    if(!isMobileMenuOpen)return
    document.addEventListener('keydown',h)
    return()=>document.removeEventListener('keydown',h)
  },[isMobileMenuOpen])

  useEffect(()=>{
    document.body.style.overflow=isMobileMenuOpen?'hidden':''
    return()=>{document.body.style.overflow=''}
  },[isMobileMenuOpen])

  useEffect(()=>{
    if(!isClient){
      getBusinessUnits().then(units=>{
        setBusinessUnits(units)
        const saved=localStorage.getItem('business_unit_id')
        const current=saved&&units.some(u=>u.id===saved)?saved:(units.find(u=>u.active)?.id??'')
        if(current){setActiveUnit(current);localStorage.setItem('business_unit_id',current)}
      }).catch(()=>setBusinessUnits([]))
    }
  },[isClient])

  const changeUnit=(id:string)=>{setActiveUnit(id);localStorage.setItem('business_unit_id',id);window.dispatchEvent(new Event('kovian:business-unit-changed'))}

  const navGroups=useMemo<NavGroup[]>(()=>{
    if(isClient)return[
      {label:t('navigation:groups.principal'),items:[
        {to:'/dashboard',label:t('navigation:sidebar.items.dashboard'),icon:BarChart3,roles:['CLIENT']},
        {to:'/workouts',label:t('navigation:sidebar.items.workouts'),icon:Activity,roles:['CLIENT']},
        {to:'/calendario',label:t('navigation:sidebar.items.agenda'),icon:CalendarDays,roles:['CLIENT']},
        {to:'/progress',label:t('navigation:sidebar.items.progress'),icon:Target,roles:['CLIENT']},
      ]},
      {label:t('navigation:groups.conta'),items:[
        {to:'/comunicacoes',label:t('navigation:sidebar.items.messages'),icon:MessageSquare,roles:['CLIENT']},
        {to:'/notifications',label:t('navigation:sidebar.items.notifications'),icon:Bell,roles:['CLIENT']},
        {to:'/memberships',label:t('navigation:sidebar.items.memberships'),icon:CreditCard,roles:['CLIENT']},
        {to:'/nutrition',label:t('navigation:sidebar.items.nutrition'),icon:Utensils,roles:['CLIENT']},
        {to:'/trainers',label:t('navigation:sidebar.items.trainers'),icon:Users2,roles:['CLIENT']},
        {to:'/profile',label:t('navigation:sidebar.items.myProfile'),icon:User2,roles:['CLIENT']},
        {to:'/conta',label:t('navigation:sidebar.items.settings'),icon:Settings2,roles:['CLIENT']},
      ]},
    ]
    if(isTrainer)return[
      {label:t('navigation:groups.principal'),items:[
        {to:'/dashboard',label:t('navigation:sidebar.items.dashboard'),icon:BarChart3,roles:['TRAINER']},
        {to:'/calendario',label:t('navigation:sidebar.items.agenda'),icon:CalendarDays,roles:['TRAINER']},
        {to:'/alunos',label:t('navigation:sidebar.items.students'),icon:Users2,roles:['TRAINER']},
        {to:'/trainer-workouts',label:t('navigation:sidebar.items.workouts'),icon:Activity,roles:['TRAINER']},
      ]},
      {label:t('navigation:groups.acompanhamento'),items:[
        {to:'/avaliacoes-fisicas',label:t('navigation:sidebar.items.evaluations'),icon:Activity,roles:['TRAINER']},
        {to:'/central-atencao',label:t('navigation:sidebar.items.attentionCenter'),icon:BellRing,roles:['TRAINER']},
        {to:'/tarefas',label:t('navigation:sidebar.items.tasks'),icon:CheckCircle2,roles:['TRAINER']},
        {to:'/relacionamento',label:t('navigation:sidebar.items.relationship'),icon:HeartPulse,roles:['TRAINER']},
        {to:'/comunicacoes',label:t('navigation:sidebar.items.messages'),icon:MessageSquare,roles:['TRAINER']},
      ]},
      {label:t('navigation:groups.gestao'),items:[
        {to:'/gestao',label:t('navigation:sidebar.items.managementCenter'),icon:BriefcaseBusiness,roles:['TRAINER']},
        {to:'/financeiro',label:t('navigation:sidebar.items.finance'),icon:DollarSign,roles:['TRAINER']},
        {to:'/analytics',label:t('navigation:sidebar.items.analytics'),icon:BarChart3,roles:['TRAINER']},
        {to:'/conteudo',label:t('navigation:sidebar.items.content'),icon:FileText,roles:['TRAINER']},
        {to:'/automacoes',label:t('navigation:sidebar.items.automations'),icon:Zap,roles:['TRAINER']},
      ]},
      {label:t('navigation:groups.conta'),items:[
        {to:'/trainer-profile',label:t('navigation:sidebar.items.myProfile'),icon:User2,roles:['TRAINER']},
        {to:'/conta',label:t('navigation:sidebar.items.settings'),icon:Settings2,roles:['TRAINER']},
      ]},
    ]
    if(isAdmin)return[
      {label:t('navigation:groups.principal'),items:[
        {to:'/dashboard',label:t('navigation:sidebar.items.dashboard'),icon:BarChart3,roles:['ADMIN']},
        {to:'/calendario',label:t('navigation:sidebar.items.agenda'),icon:CalendarDays,roles:['ADMIN']},
        {to:'/alunos',label:t('navigation:sidebar.items.students'),icon:Users2,roles:['ADMIN']},
        {to:'/financeiro',label:t('navigation:sidebar.items.finance'),icon:DollarSign,roles:['ADMIN']},
      ]},
      {label:t('navigation:groups.gestao'),items:[
        {to:'/central-profissional',label:t('navigation:sidebar.items.professionalCenter'),icon:BriefcaseBusiness,roles:['ADMIN']},
        {to:'/analytics',label:t('navigation:sidebar.items.analytics'),icon:BarChart3,roles:['ADMIN']},
        {to:'/automacoes',label:t('navigation:sidebar.items.automations'),icon:Zap,roles:['ADMIN']},
        {to:'/admin/management',label:t('navigation:sidebar.items.plans'),icon:CreditCard,roles:['ADMIN']},
        {to:'/admin/exercises',label:t('navigation:sidebar.items.exerciseManagement'),icon:Activity,roles:['ADMIN']},
        {to:'/admin/foods',label:t('navigation:sidebar.items.foodManagement'),icon:Utensils,roles:['ADMIN']},
        {to:'/admin/ia-conhecimento',label:t('navigation:sidebar.items.knowledgeBase'),icon:BookOpen,roles:['ADMIN']},
      ]},
      {label:t('navigation:groups.comunicacao'),items:[
        {to:'/notifications',label:t('navigation:sidebar.items.notifications'),icon:Bell,roles:['ADMIN']},
        {to:'/comunicacoes',label:t('navigation:sidebar.items.messages'),icon:MessageSquare,roles:['ADMIN']},
      ]},
      {label:t('navigation:groups.sistema'),items:[
        {to:'/admin',label:t('navigation:sidebar.items.administration'),icon:Settings2,roles:['ADMIN']},
        {to:'/admin/marca',label:t('navigation:sidebar.items.platformBrand'),icon:Palette,roles:['ADMIN']},
        {to:'/admin/marca-unidade',label:t('navigation:sidebar.items.unitBrand'),icon:Palette,roles:['ADMIN']},
        {to:'/conta',label:t('navigation:sidebar.items.myAccount'),icon:User2,roles:['ADMIN']},
      ]},
    ]
    return[]
  },[isAdmin,isClient,isTrainer,t])

  const mobileQuickItems=useMemo<NavItem[]>(()=>navGroups[0]?.items??[],[navGroups])

  const visibleGroups=navGroups.map(g=>({...g,items:g.items.filter(i=>!i.roles?.length||i.roles.some(r=>roles.includes(r)))})).filter(g=>g.items.length>0)
  const primaryGroups=visibleGroups.slice(0,1)
  const secondaryGroups=visibleGroups.slice(1)
  const isSecondaryRoute=secondaryGroups.some(group=>group.items.some(item=>location.pathname===item.to||location.pathname.startsWith(item.to+'/')))

  useEffect(()=>{
    if(isSecondaryRoute)setShowSecondary(true)
  },[location.pathname,isSecondaryRoute])

  const profileName=[user?.clientProfile?.firstname??user?.trainerProfile?.firstname,user?.clientProfile?.lastname??user?.trainerProfile?.lastname].filter(Boolean).join(' ')
  const emailKey=user?.email?.trim().toLowerCase()??''
  const userName=profileName||knownDisplayNames[emailKey]||(emailKey?emailKey.split('@')[0]:'KOVIAN Fitness')
  const roleLabel=roles.length?roles.map(r=>t(`common:fallbacks.${r.toLowerCase()}`)).join(' / '):t('common:fallbacks.member')
  const initials=userName.split(/[\s@.]+/).filter(Boolean).slice(0,2).map(p=>p[0]?.toUpperCase()).join('')
  const koviAiUrl=import.meta.env.VITE_KOVI_AI_URL?.trim() || window.location.protocol+'//'+window.location.hostname+':5176/app/'
  const kovianFinanceUrl=import.meta.env.VITE_KOVIAN_FINANCE_URL?.trim() || window.location.protocol+'//'+window.location.hostname+':5174/'

  const toggleGroup=(label:string)=>setOpenGroups(c=>({...c,[label]:!(c[label]??true)}))
  const renderGroups=(groups:NavGroup[],mobile=false)=><nav aria-label={t('navigation:sidebar.mainNavigation')} className="space-y-5">
    {groups.map(group=>{
      const collapsible=group.items.length>1
      const isCurrentGroup=group.items.some(item=>location.pathname===item.to||location.pathname.startsWith(item.to+'/'))
      const isOpen=openGroups[group.label]??(isCurrentGroup||group===groups[0])
      return <div key={group.label} className="space-y-1">
        <button type="button" onClick={()=>collapsible&&toggleGroup(group.label)} className="flex w-full items-center justify-between px-2 py-1 text-[10px] font-bold uppercase tracking-[0.14em] text-muted-foreground/80" aria-expanded={collapsible?isOpen:undefined}>
          <span>{group.label}</span>{collapsible&&<ChevronDown className={`h-3.5 w-3.5 transition-transform ${isOpen?'':'-rotate-90'}`}/>}
        </button>
        {(!collapsible||isOpen)&&<div className="space-y-0.5">{group.items.map(item=>{
          const Icon=item.icon
          return <NavLink key={item.to} to={item.to} onClick={()=>mobile&&setIsMobileMenuOpen(false)} className={({isActive})=>['group flex min-h-9 items-center gap-3 rounded-lg px-3 py-2 text-[13px] transition-colors duration-150',isActive?'bg-emerald-50 text-emerald-700 font-semibold':'text-muted-foreground hover:bg-emerald-50/70 hover:text-emerald-700'].join(' ')}>
            <Icon className="h-4 w-4 shrink-0 opacity-75 group-[.text-emerald-700]:opacity-100"/><span className="truncate">{item.label}</span>
          </NavLink>
        })}</div>}
      </div>
    })}
  </nav>

  const handleLogout=async()=>{await logout();setIsMobileMenuOpen(false);navigate('/login',{replace:true})}
  const accountSummary=<NavLink to="/conta" className="block rounded-xl border border-border/70 bg-muted/50 px-3 py-3 transition hover:bg-muted">
    <div className="flex items-center gap-3"><div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-emerald-500 to-emerald-600 text-[11px] font-bold text-white">{initials||'K'}</div>
      <div className="min-w-0"><p className="truncate text-sm font-semibold text-foreground">{userName}</p><p className="truncate text-[11px] text-muted-foreground">{roleLabel}</p></div></div>
  </NavLink>

  const sidebarContent=(mobile=false)=><>
    <div className="mb-6 flex items-center gap-3 px-2">
      <BrandMark className="h-9 w-9 shrink-0" logoUrl={brand?.businessUnitId ? brand.logoUrl : null} displayName={brand?.businessUnitId ? brand.displayName : getPlatformDisplayName(brand?.displayName)} />
      <div className="min-w-0"><p className="truncate text-xs font-bold uppercase tracking-[0.16em] text-primary">{brand?.businessUnitId ? brand.displayName : KOVIAN_BRAND.productName}</p><p className="text-xs text-muted-foreground">{isClient?t('navigation:clientArea'):t('navigation:professionalArea')}</p></div>
    </div>
    {renderGroups(primaryGroups,mobile)}
    {secondaryGroups.length>0&&<div className="mt-4 border-t border-border/70 pt-4">
      <button type="button" aria-expanded={showSecondary} onClick={()=>setShowSecondary(v=>!v)} className="mb-2 flex w-full items-center justify-between rounded-lg px-2 py-2 text-[10px] font-bold uppercase tracking-[0.14em] text-muted-foreground hover:bg-muted">
        <span>{t('navigation:more')}</span><MoreHorizontal className="h-4 w-4"/>
      </button>
      {showSecondary&&<>
        {renderGroups(secondaryGroups,mobile)}
        <div className="mt-3 border-t border-border/70 pt-3 space-y-1">
          <p className="px-2 py-1 text-[10px] font-bold uppercase tracking-[0.14em] text-muted-foreground/80">{t('navigation:ecosystem')}</p>
          <a href={koviAiUrl} target="_blank" rel="noopener noreferrer" onClick={()=>mobile&&setIsMobileMenuOpen(false)} className="flex min-h-9 items-center gap-3 rounded-lg px-3 py-2 text-[13px] font-medium text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"><Bot className="h-4 w-4"/><span>KOVI AI</span></a>
          {!isClient&&<a href={kovianFinanceUrl} target="_blank" rel="noopener noreferrer" onClick={()=>mobile&&setIsMobileMenuOpen(false)} className="flex min-h-9 items-center gap-3 rounded-lg px-3 py-2 text-[13px] font-medium text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"><Wallet className="h-4 w-4"/><span>KOVIAN Finance</span></a>}
        </div>
      </>}
    </div>}
  </>

  return <div className="flex min-h-screen bg-background text-foreground"><a href="#fitness-main" className="skip-link">Pular para o conteúdo</a>
    <aside className="hidden w-64 shrink-0 flex-col border-r border-border/70 bg-card px-4 py-6 shadow-sm md:flex">
      {sidebarContent()}
      <div className="mt-auto space-y-3 border-t border-border/70 pt-4">
        {accountSummary}
        <button type="button" onClick={handleLogout} className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-xs font-medium text-muted-foreground transition-colors hover:bg-red-50 hover:text-red-600"><LogOut className="h-3.5 w-3.5"/>{t('navigation:sidebar.signOut')}</button>
      </div>
    </aside>

    {isMobileMenuOpen&&<button type="button" aria-label={t('common:buttons.close')} className="fixed inset-0 z-30 bg-slate-950/25 backdrop-blur-[2px] md:hidden" onClick={()=>setIsMobileMenuOpen(false)}/>}
    <aside className={['fixed inset-y-0 left-0 z-40 flex w-72 max-w-[88vw] flex-col border-r border-border bg-card px-4 py-5 shadow-xl transition-transform md:hidden',isMobileMenuOpen?'translate-x-0':'-translate-x-full'].join(' ')} aria-hidden={!isMobileMenuOpen} inert={!isMobileMenuOpen}>
      <div className="mb-5 flex items-center justify-between gap-3"><div className="flex min-w-0 items-center gap-3"><BrandMark className="h-9 w-9 shrink-0" logoUrl={brand?.businessUnitId ? brand.logoUrl : null} displayName={brand?.businessUnitId ? brand.displayName : KOVIAN_BRAND.productName} /><div className="min-w-0"><p className="truncate text-xs font-bold uppercase tracking-[0.16em] text-primary">{brand?.businessUnitId ? brand.displayName : KOVIAN_BRAND.productName}</p><p className="text-xs text-muted-foreground">{isClient?t('navigation:clientArea'):t('navigation:professionalArea')}</p></div></div><button type="button" aria-label={t('common:buttons.close')} onClick={()=>setIsMobileMenuOpen(false)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-card text-muted-foreground hover:bg-muted"><X className="h-4 w-4"/></button></div>
      {sidebarContent(true)}
      <div className="mt-auto border-t border-border/70 pt-4">{accountSummary}</div>
    </aside>

    <div className="flex min-h-screen min-w-0 flex-1 flex-col">
      <header className="sticky top-0 z-20 border-b border-border/70 bg-card/95 backdrop-blur">
        <div className="flex h-14 items-center justify-between gap-3 px-4 md:px-7">
          <div className="flex min-w-0 items-center gap-2.5">
            <button type="button" aria-label={t('common:buttons.open')} onClick={()=>setIsMobileMenuOpen(true)} className="flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-card text-muted-foreground hover:bg-muted md:hidden"><Menu className="h-4 w-4"/></button>
            <BrandMark className="h-8 w-8 shrink-0 md:hidden" logoUrl={brand?.businessUnitId ? brand.logoUrl : null} displayName={brand?.businessUnitId ? brand.displayName : KOVIAN_BRAND.productName} />
            <div className="min-w-0">
              <p className="truncate text-[10px] font-bold uppercase tracking-[0.14em] text-primary">{brand?.businessUnitId ? brand.displayName : KOVIAN_BRAND.productName}</p>
              <p className="truncate text-xs text-muted-foreground">{roleLabel} · {userName}</p>
            </div>
          </div>
          <div className="flex shrink-0 items-center gap-2">
            {businessUnits.length>0&&<select aria-label={t('navigation:activeUnit')} value={activeUnit} onChange={e=>changeUnit(e.target.value)} className="hidden max-w-40 rounded-lg border border-border bg-card px-2.5 py-1.5 text-xs font-medium text-foreground outline-none focus:ring-2 focus:ring-primary/15 sm:block"><option value="">{t('navigation:unit')}</option>{businessUnits.map(unit=><option key={unit.id} value={unit.id}>{unit.name}</option>)}</select>}
            <LanguageSwitcher/>
            <NavLink to="/conta" aria-label={userName} className="hidden h-8 items-center gap-2 rounded-full border border-border bg-card px-2 pr-3 transition-colors hover:border-primary/30 hover:bg-emerald-50/60 md:flex"><div className="flex h-6 w-6 items-center justify-center rounded-full bg-emerald-600 text-[9px] font-bold text-white">{initials||'K'}</div><span className="max-w-28 truncate text-xs font-medium">{userName}</span></NavLink>
          </div>
        </div>
      </header>
      <main id="fitness-main" tabIndex={-1} className="min-w-0 flex-1 px-4 py-5 pb-24 md:px-7 md:py-6 md:pb-6"><Outlet/></main>

      <nav className="mobile-bottom-nav md:hidden" aria-label={t('navigation:quickNavigation')}>
        {mobileQuickItems.map(item=>{
          const Icon=item.icon
          return <NavLink key={item.to} to={item.to} className={({isActive})=>`mobile-bottom-nav__item ${isActive?'is-active':''}`}>
            <Icon className="h-5 w-5" />
            <span>{item.label}</span>
          </NavLink>
        })}
        <button type="button" className="mobile-bottom-nav__item" onClick={()=>setIsMobileMenuOpen(true)} aria-label={t('navigation:sidebar.openMenu')}>
          <MoreHorizontal className="h-5 w-5" /><span>{t('navigation:more')}</span>
        </button>
      </nav>
    </div>
  </div>
}
export default MainLayout
