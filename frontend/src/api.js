// All calls to the backend go through this file.
const TOKEN_KEY = 'hireflow_token'
const USER_KEY = 'hireflow_user'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function getStoredUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY))
  } catch {
    return null
  }
}

export function saveSession(auth) {
  localStorage.setItem(TOKEN_KEY, auth.token)
  localStorage.setItem(
    USER_KEY,
    JSON.stringify({ name: auth.name, email: auth.email, role: auth.role }),
  )
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

async function request(path, { method = 'GET', body, form } = {}) {
  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  let payload
  if (form) {
    payload = form // the browser sets the multipart Content-Type for us
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
    payload = JSON.stringify(body)
  }

  const res = await fetch(`/api${path}`, { method, headers, body: payload })

  if (!res.ok) {
    // Token expired or invalid: log out so the user can sign in again.
    if (res.status === 401 && token) {
      clearSession()
      window.location.href = '/login'
    }
    let message = `Something went wrong (${res.status})`
    try {
      const data = await res.json()
      message = data.message || message
    } catch {
      /* response had no JSON body */
    }
    throw new Error(message)
  }
  return res.status === 204 ? null : res.json()
}

export const api = {
  login: (email, password) => request('/auth/login', { method: 'POST', body: { email, password } }),
  register: (name, email, password) =>
    request('/auth/register', { method: 'POST', body: { name, email, password } }),

  listJobs: () => request('/jobs'),
  myJobs: () => request('/jobs/mine'),
  createJob: (job) => request('/jobs', { method: 'POST', body: job }),
  closeJob: (id) => request(`/jobs/${id}/close`, { method: 'PATCH' }),

  apply: (jobId, file) => {
    const form = new FormData()
    form.append('resume', file)
    return request(`/jobs/${jobId}/apply`, { method: 'POST', form })
  },
  myApplications: () => request('/applications/me'),
  jobApplications: (jobId) => request(`/jobs/${jobId}/applications`),
  updateStatus: (id, status) =>
    request(`/applications/${id}/status`, { method: 'PATCH', body: { status } }),
}

// The resume endpoint needs the JWT header, so we fetch it as a file and trigger a download.
export async function downloadResume(applicationId, fileName) {
  const res = await fetch(`/api/applications/${applicationId}/resume`, {
    headers: { Authorization: `Bearer ${getToken()}` },
  })
  if (!res.ok) throw new Error('Could not download the resume')
  const blob = await res.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName || 'resume.pdf'
  link.click()
  URL.revokeObjectURL(url)
}
