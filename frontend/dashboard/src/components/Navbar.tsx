import React from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { RootState } from '../store';
import { setCredentials, logout } from '../store/authSlice';
import { authApi } from '../api/authApi';
import { Activity, LogOut, User, Zap } from 'lucide-react';

export const Navbar: React.FC = () => {
  const dispatch = useDispatch();
  const { user, isAuthenticated } = useSelector((state: RootState) => state.auth);
  const wsConnected = useSelector((state: RootState) => state.ledger.wsConnected);
  const [isSwitching, setIsSwitching] = React.useState(false);

  const handleQuickLogin = async (username: string) => {
    setIsSwitching(true);
    try {
      const response = await authApi.login(username, 'password123');
      dispatch(setCredentials({
        user: {
          userId: response.userId,
          username: response.username,
          role: response.role,
          token: response.token,
        }
      }));
    } catch (err) {
      console.error('Quick login failed:', err);
    } finally {
      setIsSwitching(false);
    }
  };

  return (
    <header className="border-b border-gray-800 bg-[#0B0F19]/90 backdrop-blur-md sticky top-0 z-40 px-6 py-3.5">
      <div className="max-w-7xl mx-auto flex items-center justify-between">
        {/* Brand */}
        <div className="flex items-center space-x-3">
          <div className="h-10 w-10 rounded-xl bg-gradient-to-tr from-emerald-600 via-teal-500 to-cyan-400 p-0.5 shadow-lg shadow-emerald-500/20">
            <div className="h-full w-full bg-[#0B0F19] rounded-[10px] flex items-center justify-center">
              <Zap className="h-5 w-5 text-emerald-400" />
            </div>
          </div>
          <div>
            <div className="flex items-center space-x-2">
              <span className="font-extrabold text-xl tracking-tight bg-gradient-to-r from-white via-gray-200 to-gray-400 bg-clip-text text-transparent">
                ApexLedger
              </span>
              <span className="px-2 py-0.5 text-[10px] font-bold tracking-wider uppercase rounded-full bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                PROD-GRADE
              </span>
            </div>
            <p className="text-xs text-gray-400 font-mono">Distributed Double-Entry Financial Engine</p>
          </div>
        </div>

        {/* Live WebSocket Status & Quick Switchers */}
        <div className="flex items-center space-x-4">
          {/* WebSocket Status Indicator */}
          <div className="flex items-center space-x-2 px-3 py-1.5 rounded-lg bg-gray-900 border border-gray-800">
            <span className="relative flex h-2.5 w-2.5">
              {wsConnected && (
                <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75" />
              )}
              <span className={`relative inline-flex rounded-full h-2.5 w-2.5 ${wsConnected ? 'bg-emerald-500' : 'bg-rose-500'}`} />
            </span>
            <span className="text-xs font-mono font-medium text-gray-300">
              {wsConnected ? 'LIVE STOMP STREAM' : 'WS RECONNECTING'}
            </span>
          </div>

          {/* Quick Persona Switcher */}
          <div className="hidden md:flex items-center space-x-1.5 bg-gray-900/80 p-1 rounded-lg border border-gray-800 text-xs font-medium">
            <span className="text-gray-400 px-2 flex items-center space-x-1">
              <Activity className="h-3.5 w-3.5" />
              <span>Persona:</span>
            </span>
            <button
              onClick={() => handleQuickLogin('alice')}
              disabled={isSwitching}
              className={`px-2.5 py-1 rounded transition-colors ${
                user?.username === 'alice'
                  ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30'
                  : 'text-gray-400 hover:text-white hover:bg-gray-800'
              }`}
            >
              Alice (User)
            </button>
            <button
              onClick={() => handleQuickLogin('bob')}
              disabled={isSwitching}
              className={`px-2.5 py-1 rounded transition-colors ${
                user?.username === 'bob'
                  ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30'
                  : 'text-gray-400 hover:text-white hover:bg-gray-800'
              }`}
            >
              Bob (Merchant)
            </button>
            <button
              onClick={() => handleQuickLogin('auditor')}
              disabled={isSwitching}
              className={`px-2.5 py-1 rounded transition-colors ${
                user?.username === 'auditor'
                  ? 'bg-cyan-500/20 text-cyan-300 border border-cyan-500/30'
                  : 'text-gray-400 hover:text-white hover:bg-gray-800'
              }`}
            >
              Auditor (Compliance)
            </button>
          </div>

          {/* User Profile / Logout */}
          {isAuthenticated ? (
            <div className="flex items-center space-x-3 pl-2 border-l border-gray-800">
              <div className="flex items-center space-x-2">
                <div className="h-8 w-8 rounded-full bg-emerald-500/20 border border-emerald-500/30 flex items-center justify-center text-emerald-400 font-bold text-xs">
                  {user?.username?.substring(0, 2).toUpperCase()}
                </div>
                <div className="hidden lg:block text-left">
                  <div className="text-xs font-semibold text-gray-200">{user?.username}</div>
                  <div className="text-[10px] text-gray-500 font-mono">{user?.role}</div>
                </div>
              </div>
              <button
                onClick={() => dispatch(logout())}
                className="p-1.5 text-gray-400 hover:text-rose-400 hover:bg-rose-500/10 rounded-lg transition-colors"
                title="Sign out"
              >
                <LogOut className="h-4 w-4" />
              </button>
            </div>
          ) : (
            <button
              onClick={() => handleQuickLogin('alice')}
              className="flex items-center space-x-2 px-3 py-1.5 rounded-lg bg-emerald-500 hover:bg-emerald-600 text-white font-medium text-xs shadow-md shadow-emerald-500/20 transition-all"
            >
              <User className="h-3.5 w-3.5" />
              <span>Connect Wallet / Auth</span>
            </button>
          )}
        </div>
      </div>
    </header>
  );
};
