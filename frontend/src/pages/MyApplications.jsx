import { useEffect, useState } from 'react'
import { api } from '../api.js'
import MatchBar from '../components/MatchBar.jsx'
import SkillChips from '../components/SkillChips.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function MyApplications() {
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api
      .myApplications()
      .then(setItems)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  return (
    <>
      <div className="page-head">
        <h1>My applications</h1>
      </div>
      {loading && <p className="muted">Loading...</p>}
      {error && <p className="error">{error}</p>}
      {!loading && items.length === 0 && (
        <p className="muted">You have not applied to any job yet. Browse the Jobs page to get started.</p>
      )}

      <div className="grid">
        {items.map((app) => (
          <article className="card" key={app.id}>
            <div className="row-between">
              <h2>{app.jobTitle}</h2>
              <StatusBadge status={app.status} />
            </div>
            <p className="muted">Applied on {new Date(app.appliedAt).toLocaleDateString()}</p>
            <small>Resume match</small>
            <MatchBar score={app.matchScore} />
            <SkillChips skills={app.matchedSkills} variant="match" />
            <SkillChips skills={app.missingSkills} variant="missing" />
          </article>
        ))}
      </div>
    </>
  )
}
