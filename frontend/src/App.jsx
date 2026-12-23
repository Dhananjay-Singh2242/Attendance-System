import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import ProtectedRoute from "./auth/ProtectedRoute";
import LoginRedirect from "./auth/LoginRedirect";

import AppLayout from "./components/AppLayout";
import AdminAttendance from "./pages/admin/AdminAttendance";
import AdminEmployeeDetail from "./pages/admin/AdminEmployeeDetail";
import AdminEmployees from "./pages/admin/AdminEmployees";
import AdminOverview from "./pages/admin/AdminOverview";
import AdminReport from "./pages/admin/AdminReport";
import AdminRequests from "./pages/admin/AdminRequests";
import History from "./pages/employee/History";
import Requests from "./pages/employee/Requests";
import Today from "./pages/employee/Today";
import Unauthorized from "./pages/Unauthorized";

function App({ keycloak }) {
  if (!keycloak) return <div>Loading authentication...</div>;

  const guard = (role, page) => (
    <ProtectedRoute keycloak={keycloak} role={role}>{page}</ProtectedRoute>
  );

  return (
    <BrowserRouter>
      <Routes>
        {/* After Keycloak login */}
        <Route path="/" element={<LoginRedirect keycloak={keycloak} />} />

        <Route element={<AppLayout keycloak={keycloak} />}>
          <Route path="/dashboard" element={guard("USER", <Today />)} />
          <Route path="/history" element={guard("USER", <History />)} />
          <Route path="/requests" element={guard("USER", <Requests />)} />
          <Route path="/admin" element={guard("ADMIN", <AdminOverview />)} />
          <Route path="/admin/attendance" element={guard("ADMIN", <AdminAttendance />)} />
          <Route path="/admin/requests" element={guard("ADMIN", <AdminRequests />)} />
          <Route path="/admin/report" element={guard("ADMIN", <AdminReport />)} />
          <Route path="/admin/employees" element={guard("ADMIN", <AdminEmployees keycloak={keycloak} />)} />
          <Route path="/admin/employees/:id" element={guard("ADMIN", <AdminEmployeeDetail />)} />
        </Route>

        <Route path="/unauthorized" element={<Unauthorized keycloak={keycloak} />} />

        {/* Unknown URLs: back to "/", which routes by role (otherwise the page renders blank) */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
