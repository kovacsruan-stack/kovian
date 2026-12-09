import type { PoseAngleMapping } from './pose-runtime'

const canonical={
  leftShoulder:['left_shoulder','left_elbow','left_wrist'] as [string,string,string],
  rightShoulder:['right_shoulder','right_elbow','right_wrist'] as [string,string,string],
  leftElbow:['left_shoulder','left_elbow','left_wrist'] as [string,string,string],
  rightElbow:['right_shoulder','right_elbow','right_wrist'] as [string,string,string],
  leftKnee:['left_hip','left_knee','left_ankle'] as [string,string,string],
  rightKnee:['right_hip','right_knee','right_ankle'] as [string,string,string],
}

export function movementPatternToPoseMapping(pattern?: string|null): PoseAngleMapping {
  const value=(pattern??'').toLowerCase()
  if(/squat|agach|lunge|afundo|leg|perna|knee|joelho/.test(value)) return {primary:canonical.leftKnee,left:canonical.leftKnee,right:canonical.rightKnee}
  if(/curl|bicep|bíceps|tricep|tríceps|elbow|cotovelo/.test(value)) return {primary:canonical.leftElbow,left:canonical.leftElbow,right:canonical.rightElbow}
  if(/press|push|pull|row|shoulder|ombro|chest|peito/.test(value)) return {primary:canonical.leftShoulder,left:canonical.leftShoulder,right:canonical.rightShoulder}
  return {primary:canonical.leftKnee,left:canonical.leftKnee,right:canonical.rightKnee}
}
