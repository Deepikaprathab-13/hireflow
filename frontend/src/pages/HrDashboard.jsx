import { useEffect, useState } from 'react'
import { api, downloadResume } from '../api.js'
import MatchBar from '../components/MatchBar.jsx'
import SkillChips from '../components/SkillChips.jsx'
import StatusBadge, { STATUSES, statusLabel } from '../components/StatusBadge.jsx'

const EMPTY_FORM = { title: '', location: '', description: '', skills: '' }

function NewJobForm({ onCreated }) {
  const [form, setForm] = useState(EMPTY_FORM)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const update = (field) => (event) => setForm({ ...form, [field]: event.target.value })

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      const job = await api.createJob({
        title: form.title,
        location: form.location,
        description: form.description,
        requiredSkills: form.skills.split(',').map((s) => s.trim()).filter(Boolean),
      })
      setForm(EMPTY_FORM)
      onCreated(job)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <form className="card" onSubmit={submit}>
      <h2>Post a new job</h2>
      <label>
        Title
        <input value={form.title} onChange={update('title')} required />
      </label>
      <label>
        Location
        <input value={form.location} onChange={update('location')} />
      </label>
      <label>
        Description
        <textarea rows={3} value={form.description} onChange={update('description')} required />
      </label>
      <label>
        Required skills (comma separated)
        <input
          value={form.skills}
          onChange={update('skills')}
          placeholder="java, spring boot, mysql"
          required
        />
      </label>
      {error && <p className="error">{error}</p>}
      <button className="btn btn-primary" disabled={loading}>
        {loading ? 'Posting...' : 'Post job'}
      </button>
    </form>
  )
}

function Applicants({ job, onJobClosed }) {
  const [applications, setApplications] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    setLoading(true)
    setError('')
    api
      .jobApplications(job.id)
      .then(setApplications)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [job.id])

  const changeStatus = async (id, status) => {
    try {
      const updated = await api.updateStatus(id, status)
      setApplications((list) => list.map((a) => (a.id === id ? updated : a)))
    } catch (err) {
      setError(err.message)
    }
  }

  const download = async (app) => {
    try {
      await downloadResume(app.id, app.resumeFileName)
    } catch (err) {
      setError(err.message)
    }
  }

  const closeJob = async () => {
    try {
      const closed = await api.closeJob(job.id)
      onJobClosed(closed)
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <section className="card">
      <div className="row-between">
        <div>
          <h2>{job.title}</h2>
          <SkillChips skills={job.requiredSkills} />
        </div>
        {job.status === 'OPEN' ? (
          <button className="btn btn-ghost" onClick={closeJob}>
            Close job
          </button>
        ) : (
          <span className="badge badge-rejected">Closed</span>
        )}
      </div>

      {loading && <p className="muted">Loading applicants...</p>}
      {error && <p className="error">{error}</p>}
      {!loading && applications.length === 0 && <p className="muted">No applications yet.</p>}

      {applications.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Candidate</th>
                <th>Resume match</th>
                <th>Skills found</th>
                <th>Status</th>
                <th>Resume</th>
              </tr>
            </thead>
            <tbody>
              {applications.map((app) => (
                <tr key={app.id}>
                  <td>
                    <strong>{app.candidateName}</strong>
                    <br />
                    <small className="muted">{app.candidateEmail}</small>
                  </td>
                  <td style={{ minWidth: 140 }}>
                    <MatchBar score={app.matchScore} />
                  </td>
                  <td>
                    <SkillChips skills={app.matchedSkills} variant="match" />
                  </td>
                  <td>
                    <StatusBadge status={app.status} />
                    <select value={app.status} onChange={(e) => changeStatus(app.id, e.target.value)}>
                      {STATUSES.map((s) => (
                        <option key={s} value={s}>
                          {statusLabel(s)}
                        </option>
                      ))}
                    </select>
                  </td>
                  <td>
                    <button className="btn btn-ghost" onClick={() => download(app)}>
                      Download
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}

export default function HrDashboard() {
  const [jobs, setJobs] = useState([])
  const [selectedId, setSelectedId] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api
      .myJobs()
      .then((list) => {
        setJobs(list)
        if (list.length > 0) setSelectedId(list[0].id)
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  const selected = jobs.find((job) => job.id === selectedId)

  const handleCreated = (job) => {
    setJobs((list) => [job, ...list])
    setSelectedId(job.id)
  }

  const handleClosed = (closed) => {
    setJobs((list) => list.map((job) => (job.id === closed.id ? closed : job)))
  }

  return (
    <>
      <div className="page-head">
        <h1>HR dashboard</h1>
      </div>
      {error && <p className="error">{error}</p>}

      <div className="hr-layout">
        <aside>
          <NewJobForm onCreated={handleCreated} />
          <div className="card">
            <h2>My jobs</h2>
            {loading && <p className="muted">Loading...</p>}
            {!loading && jobs.length === 0 && <p className="muted">You have not posted any jobs.</p>}
            <ul className="job-list">
              {jobs.map((job) => (
                <li key={job.id}>
                  <button
                    className={`job-list-item ${job.id === selectedId ? 'active' : ''}`}
                    onClick={() => setSelectedId(job.id)}
                  >
                    <span>{job.title}</span>
                    <small>{job.status === 'OPEN' ? 'Open' : 'Closed'}</small>
                  </button>
                </li>
              ))}
            </ul>
          </div>
        </aside>

        <div>
          {selected ? (
            <Applicants key={selected.id} job={selected} onJobClosed={handleClosed} />
          ) : (
            <div className="card">
              <p className="muted">Select or post a job to see its applicants.</p>
            </div>
          )}
        </div>
      </div>
    </>
  )
}
