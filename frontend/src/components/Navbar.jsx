import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  return (
    <nav className="navbar">
      <Link to="/browse" className="nav-brand">
        <div className="logo-mark small">M</div>
        <span>MovieMatch</span>
      </Link>

      <div className="nav-links">
        <NavLink to="/browse" className={({ isActive }) => isActive ? "nav-link active" : "nav-link"}>
          Browse
        </NavLink>
        <NavLink to="/recommendations" className={({ isActive }) => isActive ? "nav-link active" : "nav-link"}>
          Recommendations
        </NavLink>
        {user && <span className="nav-user">Hi, {user.name}</span>}
        <button className="small-btn" onClick={handleLogout}>Logout</button>
      </div>
    </nav>
  );
}
