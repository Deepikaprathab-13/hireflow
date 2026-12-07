import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api.js'
import { useAuth } from '../AuthContext.jsx'
import MatchBar from '../components/MatchBar.jsx'
import SkillChips from '../components/SkillChips.jsx'

function ApplyPanel({ job }) {
  const [file, setFile] = useState(null)
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    if (!file) {
      setError('Please choose your resume (PDF).')
      return
    }
    setError('')
    setLoading(true)
    try {
      setResult(await api.apply(job.id, file))
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  // After applying, show the candidate instantly how well the resume matched.
  if (result) {
    return (
      <div className="apply-result">
        <strong>Application submitted!</strong>
        <p className="muted">Your resume matches this job:</p>
        <MatchBar score={result.matchScore} />
        {result.matchedSkills.length > 0 && (
          <>
            <small>Skills found in your resume</small>
            <SkillChips skills={result.matchedSkills} variant="match" />
          </>
        )}
        {result.missingSkills.length > 0 && (
          <>
            <small>Skills not found</small>
            <SkillChips skills={result.missingSkills} variant="missing" />
          </>
        )}
      </div>
    )
  }

  return (
    <form className="apply-form" onSubmit={submit}>
      <input type="file" accept="application/pdf,.pdf" onChange={(e) => setFile(e.target.files[0])} />
      <button className="btn btn-primary" disabled={loading}>
        {loading ? 'Submitting...' : 'Submit application'}
      </button>
      {error && <p className="error">{error}</p>}
    </form>
  )
}

export default function Jobs() {
  const { user } = useAuth()
  const [jobs, setJobs] = useState([])
  const [query, setQuery] = useState('')
  const [openJobId, setOpenJobId] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api
      .listJobs()
      .then(setJobs)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase()
    if (!q) return jobs
    return jobs.filter(
      (job) =>
        job.title.toLowerCase().includes(q) ||
        (job.location || '').toLowerCase().includes(q) ||
        job.requiredSkills.some((skill) => skill.toLowerCase().includes(q)),
    )
  }, [jobs, query])

  return (
    <>
      <div className="page-head">
        <h1>Open jobs</h1>
        <input
          className="search"
          placeholder="Search by title, skill or location"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
      </div>

      {loading && <p className="muted">Loading jobs...</p>}
      {error && <p className="error">{error}</p>}
      {!loading && filtered.length === 0 && <p className="muted">No jobs found.</p>}

      <div className="grid">
        {filtered.map((job) => (
          <article className="card job-card" key={job.id}>
            <h2>{job.title}</h2>
            <p className="muted">
              {job.location || 'Location not specified'} · Posted by {job.postedBy}
            </p>
            <p>{job.description}</p>
            <SkillChips skills={job.requiredSkills} />

            {user?.role === 'CANDIDATE' && (
              <>
                {openJobId === job.id ? (
                  <ApplyPanel job={job} />
                ) : (
                  <button className="btn btn-primary" onClick={() => setOpenJobId(job.id)}>
                    Apply with resume
                  </button>
                )}
              </>
            )}
            {!user && (
              <Link className="btn btn-primary" to="/login">
                Log in to apply
              </Link>
            )}
          </article>
        ))}
      </div>
    </>
  )
}
