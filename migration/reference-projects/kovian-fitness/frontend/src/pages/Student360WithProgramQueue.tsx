import { useParams } from 'react-router-dom'
import Student360 from './Student360'
import Student360ProgramQueue from '../components/students/Student360ProgramQueue'

const Student360WithProgramQueue = () => {
  const { clientId } = useParams<{ clientId: string }>()

  return (
    <div className="space-y-6">
      <Student360 />
      {clientId && <Student360ProgramQueue clientId={clientId} />}
    </div>
  )
}

export default Student360WithProgramQueue
