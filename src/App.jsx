import { useState, useEffect } from 'react'
import { 
  Brain, 
  Volume2, 
  Eye, 
  RefreshCw, 
  AlertTriangle, 
  Trash2, 
  Plus, 
  Search, 
  Sparkles, 
  PhoneCall, 
  Activity, 
  ShieldCheck,
  CheckCircle,
  Clock
} from 'lucide-react'

export default function App() {
  // Accessibility Mode State
  const [seniorMode, setSeniorMode] = useState(false)
  
  // Medication State for the Interactive Planner
  const [medicines, setMedicines] = useState([
    { id: 1, name: 'Amlodipine', dosage: '5mg', interval: 'Morning', time: '08:00 AM' },
    { id: 2, name: 'Metformin', dosage: '500mg', interval: 'Evening', time: '07:30 PM' }
  ])
  
  const [newMedName, setNewMedName] = useState('')
  const [newMedDosage, setNewMedDosage] = useState('')
  const [newMedTime, setNewMedTime] = useState('08:00 AM')
  const [newMedInterval, setNewMedInterval] = useState('Morning')

  // AI Chatbot State for the Gemini Advice Simulator
  const [chatInput, setChatInput] = useState('')
  const [chatHistory, setChatHistory] = useState([
    { 
      sender: 'bot', 
      text: 'Hello! I am your MediMind Clinical Support Advisor powered by Gemini AI. Ask me about your medicine, dose schedules, side-effects, or potential drug interactions.' 
    }
  ])
  
  // TTS Voice Speed and Accent
  const [ttsSpeech, setTtsSpeech] = useState('')
  const [alertMessage, setAlertMessage] = useState('')

  // Handle Senior Mode toggle
  const toggleSeniorMode = () => {
    const updated = !seniorMode
    setSeniorMode(updated)
    if (updated) {
      document.body.setAttribute('data-theme', 'senior-high-contrast')
      triggerSpeech("Senior high-contrast accessibility mode enabled. Text size increased.")
    } else {
      document.body.removeAttribute('data-theme')
      triggerSpeech("Standard dark theme active.")
    }
  }

  // Speak notification helper using Web Speech API (if supported)
  const triggerSpeech = (text) => {
    setTtsSpeech(text)
    if ('speechSynthesis' in window) {
      window.speechSynthesis.cancel()
      const utterance = new SpeechSynthesisUtterance(text)
      utterance.rate = seniorMode ? 0.8 : 1.0 // Slower for Senior accessibility
      window.speechSynthesis.speak(utterance)
    }
  }

  // Add Medication callback
  const handleAddMed = (e) => {
    e.preventDefault()
    if (!newMedName) return
    
    // Safety warnings checker inside mock planner
    let safetyNotice = ""
    if (newMedName.toLowerCase().includes('aspirin') && medicines.some(m => m.name.toLowerCase().includes('ibuprofen'))) {
      safetyNotice = "Warning: Taking Aspirin and Ibuprofen together can increase risks of stomach upset or bleeding. Please consult John's clinical primary caregiver."
    } else if (newMedName.toLowerCase().includes('metformin')) {
      safetyNotice = "Note: Metformin should typically be taken with meals to reduce gastrointestinal side effects."
    }

    const newMed = {
      id: Date.now(),
      name: newMedName,
      dosage: newMedDosage || '1 tablet',
      interval: newMedInterval,
      time: newMedTime
    }

    setMedicines([...medicines, newMed])
    setNewMedName('')
    setNewMedDosage('')
    
    let speechAlert = `Added ${newMed.name} ${newMed.dosage} scheduled for ${newMed.interval}.`
    if (safetyNotice) {
      setAlertMessage(safetyNotice)
      speechAlert += " Alert: " + safetyNotice
    } else {
      setAlertMessage('')
    }
    
    triggerSpeech(speechAlert)
  }

  // Delete Medication callback
  const handleDeleteMed = (id, name) => {
    setMedicines(medicines.filter(m => m.id !== id))
    triggerSpeech(`Removed ${name} from your medication layout.`)
  }

  // Gemini Mock Advisor Simulator Responses
  const handleSendMessage = (e) => {
    e.preventDefault()
    if (!chatInput.trim()) return

    const userMessage = chatInput
    const updatedHistory = [...chatHistory, { sender: 'user', text: userMessage }]
    setChatHistory(updatedHistory)
    setChatInput('')

    // Delay bot response
    setTimeout(() => {
      let botResponse = "I have recorded your query. Since I am your smart companion, here is clinical context: Please make sure to follow prescription details closely and log completion in your schedule charts."
      const lowerQuery = userMessage.toLowerCase()

      if (lowerQuery.includes('cough') || lowerQuery.includes('cold')) {
        botResponse = "Caution: Common over-the-counter cold medicines may raise blood pressure. Check active ingredients if you are also taking blood pressure medication like Amlodipine."
      } else if (lowerQuery.includes('interaction') || lowerQuery.includes('ibuprofen') || lowerQuery.includes('aspirin')) {
        botResponse = "Clinical Guidelines: Avoid combining multiple NSAIDs (like Ibuprofen and Naproxen) or Aspirin without guidance, as it significantly raises gastrointestinal irritation risk."
      } else if (lowerQuery.includes('missed') || lowerQuery.includes('skip')) {
        botResponse = "Rule of Thumb: If you miss a dose, take it as soon as you remember. However, if it is close to your next scheduled dosage hour, skip the missed one. Never take double doses to compensate!"
      } else if (lowerQuery.includes('side effect') || lowerQuery.includes('dizzy')) {
        botResponse = "Safety Check: Some medications like antihypertensives can cause mild dizziness when standing up quickly. If symptoms persist, notify Dr. Robertson via the fast connect panel."
      }

      setChatHistory(prev => [...prev, { sender: 'bot', text: botResponse }])
      triggerSpeech(botResponse)
    }, 850)
  }

  return (
    <div>
      {/* Header Bar */}
      <header>
        <div className="container nav-wrapper">
          <a href="#" className="logo">
            <span className="logo-icon">
              <Brain size={24} />
            </span>
            <span>MediMind Web Portal</span>
          </a>
          
          {/* Senior Accessibility Suits Toggle */}
          <button 
            onClick={toggleSeniorMode} 
            className="btn btn-secondary"
            style={{ 
              display: 'flex', 
              alignItems: 'center', 
              gap: '8px',
              backgroundColor: seniorMode ? '#fbbf24' : '',
              color: seniorMode ? '#000' : '',
              borderColor: seniorMode ? '#d97706' : ''
            }}
          >
            {seniorMode ? <Eye size={20} color="#000" /> : <Eye size={20} />}
            <strong>{seniorMode ? "Disable Senior Mode" : "Enable Senior Accessibility Suite"}</strong>
          </button>
        </div>
      </header>

      {/* Hero Overview */}
      <section className="hero">
        <div className="container">
          <div className="badge">
            <Sparkles size={16} /> Powered by Gemini Clinical Intelligence
          </div>
          <h1>
            Smart Medication Reminders with <span>Senior Accessibility Suites</span>
          </h1>
          <p style={{ fontSize: seniorMode ? '1.5rem' : '1.25rem', lineHeight: '1.4' }}>
            A comprehensive clinical guardian promoting independence. Enjoy clear, high-contrast visual layouts, direct text-to-speech voice reminders, and instant drug safety reviews.
          </p>
          
          {/* Active Voice Bar (TTS Status Display) */}
          {ttsSpeech && (
            <div style={{
              background: seniorMode ? '#fef08a' : 'rgba(37, 99, 235, 0.1)',
              border: seniorMode ? '3px solid #ca8a04' : '1px solid rgba(37, 99, 235, 0.3)',
              color: seniorMode ? '#000000' : '#60a5fa',
              padding: '16px',
              borderRadius: '12px',
              maxWidth: '700px',
              margin: '0 auto 24px auto',
              display: 'flex',
              alignItems: 'center',
              gap: '12px',
              justifyContent: 'center',
              fontStyle: 'italic',
              fontWeight: seniorMode ? '800' : '500'
            }}>
              <Volume2 size={24} className={seniorMode ? "" : "animate-pulse"} />
              <span>Voice Feedback: "{ttsSpeech}"</span>
            </div>
          )}
        </div>
      </section>

      {/* Main Feature Cards */}
      <div className="container">
        <div className="grid-3">
          <div className="card">
            <div className="card-icon">
              <Volume2 size={28} />
            </div>
            <h3>Self-Voicing Reminder</h3>
            <p style={{ fontSize: seniorMode ? '1.25rem' : '1rem' }}>
              Clear verbal instructions synthesized through Web Speech ensures individuals never fail to miss pill times even with visual impairments.
            </p>
          </div>

          <div className="card">
            <div className="card-icon">
              <Brain size={28} />
            </div>
            <h3>Clinical Interaction Scan</h3>
            <p style={{ fontSize: seniorMode ? '1.25rem' : '1rem' }}>
              Advanced drug interaction scans prevent fatal mix-ups between incompatible formulas, powered by AI models.
            </p>
          </div>

          <div className="card">
            <div className="card-icon">
              <Activity size={28} />
            </div>
            <h3>Caregiver Fast-Alerts</h3>
            <p style={{ fontSize: seniorMode ? '1.25rem' : '1rem' }}>
              One-tap connection to family medical providers, nursing caretakers, or clinics.
            </p>
          </div>
        </div>

        {/* Drug Warning Spotlights (If any) */}
        {alertMessage && (
          <div style={{
            backgroundColor: '#fff1f2',
            border: seniorMode ? '4px solid #be123c' : '1px solid #fda4af',
            borderRadius: '16px',
            padding: '24px',
            marginBottom: '40px',
            display: 'flex',
            alignItems: 'start',
            gap: '16px',
            color: '#9f1239',
            animation: 'fadeIn 0.3s ease'
          }}>
            <AlertTriangle size={36} color="#be123c" style={{ flexShrink: 0 }} />
            <div>
              <h4 style={{ fontSize: '1.25rem', fontWeight: '800', marginBottom: '4px' }}>Medication Safety Spotlight</h4>
              <p style={{ fontSize: seniorMode ? '1.3rem' : '1rem', fontWeight: '500' }}>{alertMessage}</p>
            </div>
          </div>
        )}

        {/* Live Interactive Demos Section */}
        <div className="section-title">
          <h2>Interactive Portal Simulator</h2>
          <p>Experiment with scheduling routines and ask questions to the clinical model.</p>
        </div>

        <div className="demo-container">
          
          {/* Column 1: Interactive Schedules */}
          <div className="interactive-panel">
            <h3 style={{ fontSize: '1.6rem', fontWeight: '800', marginBottom: '16px', display: 'flex', alignItems: 'center', gap: '8px' }}>
              <Clock size={24} style={{ color: 'var(--primary-light)' }} /> 
              My Med Schedules
            </h3>
            
            <form onSubmit={handleAddMed} style={{ marginBottom: '24px' }}>
              <div className="form-group">
                <label>Pill / Formula Name</label>
                <input 
                  type="text" 
                  value={newMedName} 
                  onChange={(e) => setNewMedName(e.target.value)}
                  placeholder="e.g. Aspirin, Ibuprofen, Vitamin D3" 
                  className="input-field"
                  required
                />
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
                <div className="form-group">
                  <label>Dosage Volume</label>
                  <input 
                    type="text" 
                    value={newMedDosage} 
                    onChange={(e) => setNewMedDosage(e.target.value)}
                    placeholder="e.g. 1 pill, 10ml, 1000 IU" 
                    className="input-field"
                  />
                </div>
                <div className="form-group">
                  <label>Dosage Routine</label>
                  <select 
                    value={newMedInterval} 
                    onChange={(e) => {
                      setNewMedInterval(e.target.value)
                      if (e.target.value === 'Morning') setNewMedTime('08:00 AM')
                      else if (e.target.value === 'Afternoon') setNewMedTime('01:00 PM')
                      else if (e.target.value === 'Evening') setNewMedTime('07:30 PM')
                      else if (e.target.value === 'Night') setNewMedTime('10:00 PM')
                    }}
                    className="input-field"
                    style={{ background: seniorMode ? '#fff' : '#0b0f19' }}
                  >
                    <option value="Morning">Morning (08:00 AM)</option>
                    <option value="Afternoon">Afternoon (01:00 PM)</option>
                    <option value="Evening">Evening (07:30 PM)</option>
                    <option value="Night">Night (10:00 PM)</option>
                  </select>
                </div>
              </div>

              <button type="submit" className="btn btn-primary" style={{ width: '100%', justifyContent: 'center' }}>
                <Plus size={20} /> Add to Daily Routine
              </button>
            </form>

            <div className="schedule-list">
              {medicines.map((med) => (
                <div className="schedule-item" key={med.id}>
                  <div className="med-info">
                    <div className="med-icon-pill">
                      <ShieldCheck size={20} />
                    </div>
                    <div>
                      <div className="med-name" style={{ fontSize: seniorMode ? '1.3rem' : '1.1rem' }}>
                        {med.name}
                      </div>
                      <div className="med-details" style={{ fontSize: seniorMode ? '1.1rem' : '0.9rem' }}>
                        Dose: <strong>{med.dosage}</strong>
                      </div>
                    </div>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                    <span className="med-time-tag">{med.time}</span>
                    <button 
                      onClick={() => handleDeleteMed(med.id, med.name)} 
                      className="delete-btn"
                      title="Delete prescription schedule"
                    >
                      <Trash2 size={20} />
                    </button>
                  </div>
                </div>
              ))}
              {medicines.length === 0 && (
                <p style={{ textAlign: 'center', color: 'var(--text-muted)', padding: '24px 0' }}>
                  No routine medications registered. Type above to add!
                </p>
              )}
            </div>
          </div>

          {/* Column 2: AI Clinical Guardian Advisor */}
          <div className="interactive-panel">
            <h3 style={{ fontSize: '1.6rem', fontWeight: '800', marginBottom: '16px', display: 'flex', alignItems: 'center', gap: '8px' }}>
              <Sparkles size={24} style={{ color: 'var(--accent-teal-light)' }} />
              Gemini AI Advisor
            </h3>
            
            <p style={{ color: 'var(--text-secondary)', marginBottom: '16px', fontSize: seniorMode ? '1.15rem' : '0.95rem' }}>
              Ask safety questions or simulate clinical queries regarding your current medication schedules.
            </p>

            <div className="chat-window">
              <div className="chat-history">
                {chatHistory.map((msg, i) => (
                  <div key={i} className={`chat-msg ${msg.sender}`}>
                    <strong style={{ display: 'block', fontSize: '0.8rem', opacity: 0.7, marginBottom: '4px' }}>
                      {msg.sender === 'bot' ? 'CLINICAL GUARDIAN' : 'MY PRACTICE QUERY'}
                    </strong>
                    <span style={{ fontSize: seniorMode ? '1.2rem' : '0.95rem', fontWeight: seniorMode ? '700' : '400' }}>
                      {msg.text}
                    </span>
                  </div>
                ))}
              </div>

              <form onSubmit={handleSendMessage} className="chat-input-row">
                <input 
                  type="text" 
                  value={chatInput}
                  onChange={(e) => setChatInput(e.target.value)}
                  placeholder="Ask a question (e.g. side effects, double dose...)"
                  style={{ fontSize: seniorMode ? '1.15rem' : '1rem' }}
                />
                <button type="submit" className="chat-send-btn">
                  Send
                </button>
              </form>
            </div>

            {/* Simulated Suggestions */}
            <div style={{ marginTop: '16px', display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
              <span style={{ fontSize: '0.85rem', color: 'var(--text-muted)', display: 'block', width: '100%' }}>Sample queries:</span>
              <button 
                onClick={() => setChatInput("What should I do if I missed a dose?")}
                className="btn btn-secondary" 
                style={{ padding: '6px 12px', fontSize: '0.85rem', borderRadius: '24px' }}
              >
                Missed dose rule
              </button>
              <button 
                onClick={() => setChatInput("Are there any side effects with Metformin?")}
                className="btn btn-secondary" 
                style={{ padding: '6px 12px', fontSize: '0.85rem', borderRadius: '24px' }}
              >
                Metformin side effects
              </button>
              <button 
                onClick={() => setChatInput("Can I mix Aspirin with Ibuprofen?")}
                className="btn btn-secondary" 
                style={{ padding: '6px 12px', fontSize: '0.85rem', borderRadius: '24px' }}
              >
                Aspirin & Ibuprofen
              </button>
            </div>

          </div>

        </div>
      </div>

      {/* Presentation Footer */}
      <footer>
        <div className="container">
          <p>© 2026 MediMind Health Guardians. Providing smart assistive guidance safely.</p>
        </div>
      </footer>
    </div>
  )
}
