import { lazy, Suspense } from "react";
import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import AdminLayout from "./components/AdminLayout";
import { AuthProvider } from "./context/AuthContext";
import { ToastProvider } from "./context/ToastContext";
import { useAuth } from "./context/useAuth";
import { Spinner } from "./components/ui";

const ApplicationsPage = lazy(() => import("./features/applications/ApplicationsPage"));
const GuidePage = lazy(() => import("./features/guide/GuidePage"));
const LinkGatePage = lazy(() => import("./features/link-gate/LinkGatePage"));
const LoginPage = lazy(() => import("./features/auth/LoginPage"));
const OperationsPage = lazy(() => import("./features/operations/OperationsPage"));
const ReportsPage = lazy(() => import("./features/reports/ReportsPage"));
const StatsPage = lazy(() => import("./features/stats/StatsPage"));
const PoliciesPage = lazy(() => import("./features/policies/PoliciesPage"));
const ThreatDetailPage = lazy(() => import("./features/threats/ThreatDetailPage"));
const ThreatsPage = lazy(() => import("./features/threats/ThreatsPage"));
const UserDetailPage = lazy(() => import("./features/users/UserDetailPage"));
const UsersPage = lazy(() => import("./features/users/UsersPage"));
const BulletinsPage = lazy(() => import("./features/news/BulletinsPage"));
const TrainingPage = lazy(() => import("./features/training/TrainingPage"));
const SecurityRulesPage = lazy(() => import("./features/security-rules/SecurityRulesPage"));

function Protected({ children }) {
  const { isAuthenticated } = useAuth();
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <ToastProvider>
        <BrowserRouter>
          <Suspense fallback={<Spinner />}>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route
                path="/"
                element={
                  <Protected>
                    <AdminLayout />
                  </Protected>
                }
              >
                <Route index element={<StatsPage />} />
                <Route path="threats" element={<ThreatsPage />} />
                <Route path="threats/:threatId" element={<ThreatDetailPage />} />
                <Route path="reports" element={<ReportsPage />} />
                <Route path="links" element={<LinkGatePage />} />
                <Route path="applications" element={<ApplicationsPage />} />
                <Route path="users" element={<UsersPage />} />
                <Route path="users/:userId" element={<UserDetailPage />} />
                <Route path="guide" element={<GuidePage />} />
                <Route path="legal" element={<PoliciesPage />} />
                <Route path="training" element={<TrainingPage />} />
                <Route path="operations" element={<OperationsPage />} />
                <Route path="detection" element={<SecurityRulesPage />} />
                <Route path="news" element={<BulletinsPage />} />
              </Route>
              <Route path="link-gate" element={<Navigate to="/links" replace />} />
              <Route path="security-rules" element={<Navigate to="/detection" replace />} />
              <Route path="bulletins" element={<Navigate to="/news" replace />} />
              <Route path="policies" element={<Navigate to="/legal" replace />} />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </Suspense>
        </BrowserRouter>
      </ToastProvider>
    </AuthProvider>
  );
}
