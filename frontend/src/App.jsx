import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './AuthContext.jsx'
import Navbar from './components/Navbar.jsx'
import Jobs from './pages/Jobs.jsx'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import MyApplications from './pages/MyApplications.jsx'
import HrDashboard from './pages/HrDashboard.jsx'

// Only lets users with the right role open a page.
function RequireRole({ role, children }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (user.role !== role) return <Navigate to="/" replace />
  return children
}

export default function App() {
  return (
    <>
      <Navbar />
      <main className="container">
        <Routes>
          <Route path="/" element={<Jobs />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route
            path="/my-applications"
            element={
              <RequireRole role="CANDIDATE">
                <MyApplications />
              </RequireRole>
            }
          />
          <Route
            path="/hr"
            element={
              <RequireRole role="HR">
                <HrDashboard />
              </RequireRole>
            }
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  )
}
