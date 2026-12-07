import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../AuthContext.jsx'

export default function Navbar() {
  const { user, signOut } = useAuth()
  const navigate = useNavigate()

  const logout = () => {
    signOut()
    navigate('/login')
  }

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <Link to="/" className="brand">
          Hire<span>Flow</span>
        </Link>
        <nav className="nav-links">
          <NavLink to="/" end>
            Jobs
          </NavLink>
          {user?.role === 'CANDIDATE' && <NavLink to="/my-applications">My applications</NavLink>}
          {user?.role === 'HR' && <NavLink to="/hr">HR dashboard</NavLink>}
        </nav>
        <div className="nav-user">
          {user ? (
            <>
              <span className="nav-name">
                {user.name} <small>({user.role === 'HR' ? 'HR' : 'Candidate'})</small>
              </span>
              <button className="btn btn-ghost" onClick={logout}>
                Log out
              </button>
            </>
          ) : (
            <>
              <Link className="btn btn-ghost" to="/login">
                Log in
              </Link>
              <Link className="btn btn-primary" to="/register">
                Sign up
              </Link>
            </>
          )}
        </div>
      </div>
    </header>
  )
}
