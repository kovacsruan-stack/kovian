import type { PoseAngleMapping, PoseFrame } from './pose-runtime'
import { registerPoseRuntimeFactory, type PoseRuntime } from './pose-provider'

export type BrowserPoseEngine = {
  start: (video: HTMLVideoElement, onFrame: (frame: PoseFrame) => void, mapping: PoseAngleMapping) => Promise<void> | void
  stop: () => Promise<void> | void
}

declare global {
  interface Window {
    __KOVIAN_POSE_ENGINE__?: BrowserPoseEngine
  }
}

class BrowserPoseRuntime implements PoseRuntime {
  private currentStatus: PoseRuntime['status']='idle'
  private readonly listeners=new Set<(frame: PoseFrame)=>void>()
  constructor(private readonly mapping:PoseAngleMapping,private readonly engine:BrowserPoseEngine){}

  get status(){return this.currentStatus}

  async start(video:HTMLVideoElement){
    if(this.currentStatus==='running') return
    if(this.currentStatus==='starting') return
    this.currentStatus='starting'
    try{
      this.currentStatus='running'
      await this.engine.start(video,(frame)=>{
        if(this.currentStatus!=='running') return
        for(const listener of this.listeners) listener(frame)
      },this.mapping)
    }catch(error){
      this.currentStatus='error'
      throw error
    }
  }

  async stop(){
    if(this.currentStatus==='stopped'||this.currentStatus==='idle') { this.listeners.clear(); return }
    try{await this.engine.stop()}finally{this.currentStatus='stopped';this.listeners.clear()}
  }

  subscribe(listener:(frame:PoseFrame)=>void){
    this.listeners.add(listener)
    return()=>this.listeners.delete(listener)
  }
}

export function registerBrowserPoseRuntime(): boolean {
  if(typeof window==='undefined'||!window.__KOVIAN_POSE_ENGINE__) return false
  const engine=window.__KOVIAN_POSE_ENGINE__
  registerPoseRuntimeFactory((mapping)=>new BrowserPoseRuntime(mapping,engine))
  return true
}

export function hasBrowserPoseRuntime(): boolean {
  return typeof window!=='undefined'&&Boolean(window.__KOVIAN_POSE_ENGINE__)
}
