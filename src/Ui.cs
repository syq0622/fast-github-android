using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Net;
using System.Text;
using System.Threading;
using System.Windows.Forms;

namespace FastGet
{
    // ============================ 视觉规范 ============================
    static class T
    {
        public static bool Dark = true;

        public static Color Bg, Card, Card2, CardHi, Border, BorderHi;
        public static Color Text, Dim, Dim2, Accent, Accent2, Warn, Bad, Sel;
        public static Color OnAccent, AccentDown, AccentHover, AccentEdge;
        public static Color Track, GridLine, Zebra, RowHover, DescZh, CardInk, Sep;
        public static Color DisabledFill, DisabledText, BtnDown, GhostFill, GhostFillDown, DangerHover, DangerDown;

        static T() { SetTheme(true); }

        public static void SetTheme(bool dark)
        {
            Dark = dark;
            if (dark)
            {
                Bg = Color.FromArgb(8, 11, 16);
                Card = Color.FromArgb(16, 22, 30);
                Card2 = Color.FromArgb(21, 29, 39);
                CardHi = Color.FromArgb(28, 39, 51);
                Border = Color.FromArgb(38, 50, 64);
                BorderHi = Color.FromArgb(64, 150, 185);
                Text = Color.FromArgb(238, 246, 252);
                Dim = Color.FromArgb(148, 165, 182);
                Dim2 = Color.FromArgb(112, 130, 148);
                Accent = Color.FromArgb(45, 226, 230);
                Accent2 = Color.FromArgb(43, 224, 143);
                Warn = Color.FromArgb(255, 179, 71);
                Bad = Color.FromArgb(255, 92, 108);
                Sel = Color.FromArgb(24, 52, 66);
                OnAccent = Color.FromArgb(6, 18, 22);
                AccentDown = Color.FromArgb(28, 150, 158);
                AccentHover = Color.FromArgb(80, 240, 244);
                AccentEdge = Color.FromArgb(130, 250, 252);
                Track = Color.FromArgb(20, 27, 36);
                GridLine = Color.FromArgb(26, 35, 45);
                Zebra = Color.FromArgb(12, 17, 24);
                RowHover = Color.FromArgb(21, 30, 41);
                DescZh = Color.FromArgb(176, 192, 206);
                CardInk = Color.FromArgb(11, 15, 21);
                Sep = Color.FromArgb(26, 35, 45);
                DisabledFill = Color.FromArgb(20, 26, 33);
                DisabledText = Color.FromArgb(88, 100, 112);
                BtnDown = Color.FromArgb(18, 25, 33);
                GhostFill = Color.FromArgb(6, 10, 14);
                GhostFillDown = Color.FromArgb(18, 26, 34);
                DangerHover = Color.FromArgb(46, 22, 28);
                DangerDown = Color.FromArgb(58, 26, 32);
            }
            else
            {
                Bg = Color.FromArgb(231, 236, 243);
                Card = Color.FromArgb(255, 255, 255);
                Card2 = Color.FromArgb(244, 247, 251);
                CardHi = Color.FromArgb(232, 238, 246);
                Border = Color.FromArgb(197, 209, 222);
                BorderHi = Color.FromArgb(44, 143, 176);
                Text = Color.FromArgb(22, 32, 43);
                Dim = Color.FromArgb(78, 97, 115);
                Dim2 = Color.FromArgb(124, 141, 158);
                Accent = Color.FromArgb(12, 138, 162);
                Accent2 = Color.FromArgb(15, 148, 96);
                Warn = Color.FromArgb(176, 105, 0);
                Bad = Color.FromArgb(198, 44, 60);
                Sel = Color.FromArgb(219, 240, 246);
                OnAccent = Color.FromArgb(255, 255, 255);
                AccentDown = Color.FromArgb(9, 112, 132);
                AccentHover = Color.FromArgb(20, 158, 184);
                AccentEdge = Color.FromArgb(80, 186, 206);
                Track = Color.FromArgb(228, 234, 242);
                GridLine = Color.FromArgb(223, 230, 239);
                Zebra = Color.FromArgb(248, 250, 253);
                RowHover = Color.FromArgb(240, 245, 250);
                DescZh = Color.FromArgb(34, 48, 60);
                CardInk = Color.FromArgb(236, 241, 247);
                Sep = Color.FromArgb(214, 222, 232);
                DisabledFill = Color.FromArgb(237, 241, 246);
                DisabledText = Color.FromArgb(167, 180, 194);
                BtnDown = Color.FromArgb(226, 233, 242);
                GhostFill = Color.FromArgb(255, 255, 255);
                GhostFillDown = Color.FromArgb(240, 244, 249);
                DangerHover = Color.FromArgb(253, 236, 238);
                DangerDown = Color.FromArgb(250, 220, 224);
            }
        }

        public static Font Ui = new Font("Microsoft YaHei UI", 9f);
        public static Font Small = new Font("Microsoft YaHei UI", 8.5f);
        public static Font Title = new Font("Microsoft YaHei UI", 10.5f, FontStyle.Bold);
        public static Font Big = new Font("Microsoft YaHei UI", 13.5f, FontStyle.Bold);
        public static Font Mono = new Font("Consolas", 10f, FontStyle.Bold);
        public static float Scale = 1f;

        public static void Init(float s)
        {
            if (s < 0.8f) s = 0.8f;
            Scale = s;
            Ui = new Font("Microsoft YaHei UI", 9f * s);
            Small = new Font("Microsoft YaHei UI", 8.5f * s);
            Title = new Font("Microsoft YaHei UI", 10.5f * s, FontStyle.Bold);
            Big = new Font("Microsoft YaHei UI", 13.5f * s, FontStyle.Bold);
            Mono = new Font("Consolas", 10f * s, FontStyle.Bold);
        }

        public static Font Get(int role)
        {
            if (role == 1) return Small;
            if (role == 2) return Title;
            if (role == 3) return Big;
            if (role == 4) return Mono;
            return Ui;
        }

        // 控件底色：卡片上是卡片色，其它跟随父容器
        public static Color BgOf(Control p)
        {
            if (p == null) return Bg;
            Card cd = p as Card;
            if (cd != null) return Card;
            return p.BackColor;
        }

        public static GraphicsPath Round(Rectangle r, int rad)
        {
            GraphicsPath p = new GraphicsPath();
            if (rad <= 1) { p.AddRectangle(r); return p; }
            int d = rad * 2;
            if (d > r.Width) d = Math.Max(2, r.Width);
            if (d > r.Height) d = Math.Max(2, r.Height);
            p.AddArc(r.X, r.Y, d, d, 180, 90);
            p.AddArc(r.Right - d, r.Y, d, d, 270, 90);
            p.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90);
            p.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
            p.CloseFigure();
            return p;
        }

        public static void FillRound(Graphics g, Rectangle r, int rad, Color c)
        {
            using (GraphicsPath p = Round(r, rad))
            using (SolidBrush b = new SolidBrush(c))
                g.FillPath(b, p);
        }

        public static void StrokeRound(Graphics g, Rectangle r, int rad, Color c, float w)
        {
            using (GraphicsPath p = Round(r, rad))
            using (Pen pen = new Pen(c, w))
                g.DrawPath(pen, p);
        }
    }

    enum Fs { Inherit = -1, Ui = 0, Small = 1, Title = 2, Big = 3, Mono = 4 }

    // ============================ 基础控件 ============================
    class Card : Panel
    {
        public string Title = "";
        public string Hint = "";
        public int Radius = 10;

        public Card()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = T.Bg;
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            Rectangle r = new Rectangle(0, 0, Width - 1, Height - 1);
            T.FillRound(g, r, Radius, T.Card);
            T.StrokeRound(g, r, Radius, T.Border, 1f);
            if (Title.Length > 0)
            {
                int x = (int)(14 * T.Scale), y = (int)(14 * T.Scale);
                using (SolidBrush b = new SolidBrush(T.Accent))
                    g.FillRectangle(b, x, y, Math.Max(2, (int)(3 * T.Scale)), (int)(14 * T.Scale));
                TextRenderer.DrawText(g, Title, T.Title, new Point(x + (int)(9 * T.Scale), (int)(11 * T.Scale)), T.Text);
            }
            if (Hint.Length > 0)
                TextRenderer.DrawText(g, Hint, T.Small, new Point((int)(14 * T.Scale), Height - (int)(23 * T.Scale)), T.Dim2);
        }
    }

    class FlatBtn : Button
    {
        public bool Primary = false;
        public bool Danger = false;
        public bool Ghost = false;
        bool hover, down;

        public FlatBtn()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint, true);
            FlatStyle = FlatStyle.Flat;
            FlatAppearance.BorderSize = 0;
            BackColor = T.Card2;
            ForeColor = T.Text;
            Font = T.Ui;
            Cursor = Cursors.Hand;
            UseVisualStyleBackColor = false;
        }

        protected override void OnMouseEnter(EventArgs e) { hover = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hover = false; down = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e) { down = true; Invalidate(); base.OnMouseDown(e); }
        protected override void OnMouseUp(MouseEventArgs e) { down = false; Invalidate(); base.OnMouseUp(e); }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            Rectangle r = new Rectangle(0, 0, Width - 1, Height - 1);
            int rad = (int)(7 * T.Scale);
            Color fill = T.Card2, border = T.Border, text = T.Text;

            if (Primary)
            {
                fill = down ? T.AccentDown : (hover ? T.AccentHover : T.Accent);
                border = hover ? T.AccentEdge : T.Accent;
                text = T.OnAccent;
            }
            else if (Danger)
            {
                fill = down ? T.DangerDown : (hover ? T.DangerHover : T.Card2);
                border = hover ? T.Bad : T.Border;
                text = hover ? T.Bad : T.Dim;
            }
            else if (Ghost)
            {
                fill = down ? T.GhostFillDown : T.GhostFill;
                border = hover ? T.BorderHi : T.Border;
            }
            else
            {
                fill = down ? T.BtnDown : (hover ? T.CardHi : T.Card2);
                border = hover ? T.BorderHi : T.Border;
            }
            if (!Enabled) { fill = T.DisabledFill; border = T.Border; text = T.DisabledText; }

            T.FillRound(g, r, rad, fill);
            T.StrokeRound(g, r, rad, border, 1f);
            TextRenderer.DrawText(g, Text, Font, r, text,
                TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.EndEllipsis);
        }
    }

    class InputBox : Panel
    {
        public TextBox Box = new TextBox();
        public string Placeholder = "";
        Label ph = new Label();
        bool focus;

        public InputBox()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = T.Card2;
            Box.BorderStyle = BorderStyle.None;
            Box.BackColor = T.Card2;
            Box.ForeColor = T.Text;
            Box.Font = T.Ui;

            ph.BackColor = T.Card2;
            ph.ForeColor = T.Dim2;
            ph.Font = T.Ui;
            ph.AutoSize = false;
            ph.TextAlign = ContentAlignment.MiddleLeft;
            ph.Cursor = Cursors.IBeam;
            ph.Click += delegate { Box.Focus(); };

            Controls.Add(Box);
            Controls.Add(ph);
            ph.BringToFront();

            Box.GotFocus += delegate { focus = true; SyncPh(); Invalidate(); };
            Box.LostFocus += delegate { focus = false; SyncPh(); Invalidate(); };
            Box.TextChanged += delegate { SyncPh(); };
        }

        public override string Text { get { return Box.Text; } set { Box.Text = value; SyncPh(); } }

        void SyncPh()
        {
            ph.Text = Placeholder;
            ph.Visible = Box.TextLength == 0 && Placeholder.Length > 0;
        }

        protected override void OnResize(EventArgs e)
        {
            base.OnResize(e);
            int pad = (int)(11 * T.Scale);
            Box.Font = T.Ui;
            int h = Box.PreferredHeight;
            Box.SetBounds(pad, (Height - h) / 2, Math.Max(10, Width - pad * 2), h);
            ph.Font = T.Ui;
            ph.SetBounds(pad, 0, Math.Max(10, Width - pad * 2), Height);
            ph.BringToFront();
            SyncPh();
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            Rectangle r = new Rectangle(0, 0, Width - 1, Height - 1);
            int rad = (int)(8 * T.Scale);
            T.FillRound(g, r, rad, T.Card2);
            T.StrokeRound(g, r, rad, focus ? T.Accent : T.Border, 1f);
        }

        public void RefreshCue() { SyncPh(); }

        public void ApplyTheme()
        {
            BackColor = T.Card2;
            Box.BackColor = T.Card2;
            Box.ForeColor = T.Text;
            Box.Font = T.Ui;
            ph.BackColor = T.Card2;
            ph.ForeColor = T.Dim2;
            ph.Font = T.Ui;
            OnResize(EventArgs.Empty);
            Invalidate();
        }
    }

    class DarkMenu : ToolStripRenderer
    {
        protected override void OnRenderToolStripBackground(ToolStripRenderEventArgs e)
        {
            using (SolidBrush b = new SolidBrush(T.Card2)) e.Graphics.FillRectangle(b, e.AffectedBounds);
        }
        protected override void OnRenderToolStripBorder(ToolStripRenderEventArgs e)
        {
            using (Pen p = new Pen(T.Border)) e.Graphics.DrawRectangle(p, 0, 0, e.ToolStrip.Width - 1, e.ToolStrip.Height - 1);
        }
        protected override void OnRenderMenuItemBackground(ToolStripItemRenderEventArgs e)
        {
            bool sel = e.Item.Selected;
            Rectangle r = new Rectangle(2, 1, e.Item.Width - 4, e.Item.Height - 2);
            T.FillRound(e.Graphics, r, 4, sel ? T.Sel : T.Card2);
        }
    }

    class Sel : Control
    {
        public List<string> Items = new List<string>();
        public event EventHandler Changed;
        int sel = -1;
        bool hover;

        public Sel()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = T.Card2;
            Font = T.Ui;
            Cursor = Cursors.Hand;
        }

        public void AddItems(params string[] a) { for (int i = 0; i < a.Length; i++) Items.Add(a[i]); }

        public int SelectedIndex
        {
            get { return sel; }
            set
            {
                if (value < -1) value = -1;
                if (value >= Items.Count) value = Items.Count - 1;
                sel = value;
                Invalidate();
                if (Changed != null) Changed(this, EventArgs.Empty);
            }
        }

        public string Cur { get { return sel >= 0 && sel < Items.Count ? Items[sel] : ""; } }

        void SetSel(int i)
        {
            sel = i;
            Invalidate();
            if (Changed != null) Changed(this, EventArgs.Empty);
        }

        protected override void OnMouseEnter(EventArgs e) { hover = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hover = false; Invalidate(); base.OnMouseLeave(e); }

        protected override void OnMouseDown(MouseEventArgs e)
        {
            if (Items.Count == 0) return;
            ContextMenuStrip m = new ContextMenuStrip();
            m.Renderer = new DarkMenu();
            m.ShowImageMargin = false;
            m.DropShadowEnabled = false;
            m.BackColor = T.Card2;
            m.ForeColor = T.Text;
            m.Font = T.Ui;
            for (int i = 0; i < Items.Count; i++)
            {
                int idx = i;
                ToolStripMenuItem it = new ToolStripMenuItem(Items[i]);
                it.ForeColor = i == sel ? T.Accent : T.Text;
                it.BackColor = T.Card2;
                it.Padding = new Padding(6, 3, 6, 3);
                it.Click += delegate { SetSel(idx); };
                m.Items.Add(it);
            }
            m.Show(this, new Point(0, Height + 2));
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            Rectangle r = new Rectangle(0, 0, Width - 1, Height - 1);
            int rad = (int)(7 * T.Scale);
            T.FillRound(g, r, rad, hover ? T.CardHi : T.Card2);
            T.StrokeRound(g, r, rad, hover ? T.BorderHi : T.Border, 1f);
            int arrowW = (int)(22 * T.Scale);
            TextRenderer.DrawText(g, Cur, T.Ui,
                new Rectangle((int)(10 * T.Scale), 0, Width - arrowW - (int)(10 * T.Scale), Height),
                Cur.Length > 0 ? T.Text : T.Dim2,
                TextFormatFlags.VerticalCenter | TextFormatFlags.Left | TextFormatFlags.EndEllipsis);
            // 下拉箭头
            int cx = Width - arrowW / 2 - (int)(4 * T.Scale);
            int cy = Height / 2;
            float w2 = 4.2f * T.Scale;
            using (Pen p = new Pen(hover ? T.Accent : T.Dim, Math.Max(1.4f, 1.5f * T.Scale)))
            {
                p.StartCap = LineCap.Round; p.EndCap = LineCap.Round;
                g.DrawLines(p, new PointF[] { new PointF(cx - w2, cy - 2f), new PointF(cx, cy + 2.4f), new PointF(cx + w2, cy - 2f) });
            }
        }
    }

    class Step : Control
    {
        public int Minimum = 1, Maximum = 64;
        int val = 16;
        public event EventHandler Changed;
        int hot = -1;

        public Step()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = T.Card2;
            Font = T.Ui;
            Cursor = Cursors.Hand;
        }

        public int Value
        {
            get { return val; }
            set
            {
                int v = value; if (v < Minimum) v = Minimum; if (v > Maximum) v = Maximum;
                if (v == val) return;
                val = v; Invalidate();
                if (Changed != null) Changed(this, EventArgs.Empty);
            }
        }

        int BoxW { get { return Math.Min(Height, Width / 3); } }
        Rectangle MinusR { get { return new Rectangle(0, 0, BoxW, Height); } }
        Rectangle PlusR { get { return new Rectangle(Width - BoxW, 0, BoxW, Height); } }

        protected override void OnMouseMove(MouseEventArgs e)
        {
            int h = MinusR.Contains(e.Location) ? 0 : (PlusR.Contains(e.Location) ? 2 : 1);
            if (h != hot) { hot = h; Invalidate(); }
            base.OnMouseMove(e);
        }

        protected override void OnMouseLeave(EventArgs e) { hot = -1; Invalidate(); base.OnMouseLeave(e); }

        protected override void OnMouseDown(MouseEventArgs e)
        {
            if (MinusR.Contains(e.Location)) Value = val - 1;
            else if (PlusR.Contains(e.Location)) Value = val + 1;
            else if (val == 0) Value = Minimum;
            base.OnMouseDown(e);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            Rectangle r = new Rectangle(0, 0, Width - 1, Height - 1);
            int rad = (int)(7 * T.Scale);
            T.FillRound(g, r, rad, T.Card2);
            T.StrokeRound(g, r, rad, T.Border, 1f);
            int bh = (int)(9 * T.Scale);
            using (Pen p = new Pen(hot == 0 ? T.Accent : T.Dim, Math.Max(1.4f, 1.6f * T.Scale)))
            {
                p.StartCap = LineCap.Round; p.EndCap = LineCap.Round;
                int cx = BoxW / 2, cy = Height / 2;
                g.DrawLine(p, cx - bh, cy, cx + bh, cy);
                cx = Width - BoxW / 2;
                g.DrawLine(p, cx - bh, cy, cx + bh, cy);
                g.DrawLine(p, cx, cy - bh, cx, cy + bh);
            }
            TextRenderer.DrawText(g, val.ToString(), T.Ui,
                new Rectangle(BoxW, 0, Width - BoxW * 2, Height), T.Text,
                TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter);
        }
    }

    class FlatCheck : CheckBox
    {
        public FlatCheck()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint, true);
            BackColor = T.Card;
            ForeColor = T.Dim;
            Font = T.Ui;
            Cursor = Cursors.Hand;
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            int s = (int)(16 * T.Scale);
            int y = (Height - s) / 2;
            Rectangle box = new Rectangle(1, y, s, s);
            T.FillRound(g, box, (int)(4 * T.Scale), Checked ? T.Accent : T.Card2);
            T.StrokeRound(g, box, (int)(4 * T.Scale), Checked ? T.Accent : T.Border, 1f);
            if (Checked)
            {
                using (Pen p = new Pen(T.CardInk, Math.Max(1.6f, 2f * T.Scale)))
                {
                    p.StartCap = LineCap.Round;
                    p.EndCap = LineCap.Round;
                    g.DrawLines(p, new PointF[]
                    {
                        new PointF(box.X + s * 0.24f, box.Y + s * 0.52f),
                        new PointF(box.X + s * 0.44f, box.Y + s * 0.72f),
                        new PointF(box.X + s * 0.78f, box.Y + s * 0.30f)
                    });
                }
            }
            TextRenderer.DrawText(g, Text, T.Ui,
                new Rectangle(s + (int)(8 * T.Scale), 0, Width - s - (int)(8 * T.Scale), Height),
                ForeColor, TextFormatFlags.VerticalCenter | TextFormatFlags.Left | TextFormatFlags.EndEllipsis);
        }
    }

    class DarkList : ListView
    {
        [System.Runtime.InteropServices.DllImport("uxtheme.dll", CharSet = System.Runtime.InteropServices.CharSet.Unicode)]
        static extern int SetWindowTheme(IntPtr hWnd, string sub, string idList);

        bool fitting;
        public int LastColMin = 80;

        public DarkList()
        {
            View = View.Details;
            FullRowSelect = true;
            OwnerDraw = true;
            MultiSelect = false;
            BorderStyle = BorderStyle.None;
            BackColor = T.Card2;
            ForeColor = T.Text;
            Font = T.Ui;
            HeaderStyle = ColumnHeaderStyle.Nonclickable;
            SetStyle(ControlStyles.OptimizedDoubleBuffer | ControlStyles.AllPaintingInWmPaint, true);
        }

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            ApplyDark();
        }

        public void ApplyDark()
        {
            if (!IsHandleCreated) return;
            try { SetWindowTheme(Handle, T.Dark ? "DarkMode_Explorer" : "Explorer", null); } catch { }
        }

        public void ApplyTheme()
        {
            BackColor = T.Card2;
            ForeColor = T.Text;
            Font = T.Ui;
            ApplyDark();
            Invalidate();
        }

        public void FitColumns()
        {
            if (fitting || !IsHandleCreated || Columns.Count == 0) return;
            fitting = true;
            try
            {
                int total = 0;
                for (int i = 0; i < Columns.Count - 1; i++) total += Columns[i].Width;
                int last = ClientSize.Width - total;
                if (last < LastColMin) last = LastColMin;
                if (Math.Abs(Columns[Columns.Count - 1].Width - last) > 2)
                    Columns[Columns.Count - 1].Width = last;
            }
            catch { }
            finally { fitting = false; }
        }

        protected override void OnResize(EventArgs e) { base.OnResize(e); FitColumns(); }

        protected override void OnDrawColumnHeader(DrawListViewColumnHeaderEventArgs e)
        {
            using (SolidBrush b = new SolidBrush(T.Track))
                e.Graphics.FillRectangle(b, e.Bounds);
            TextRenderer.DrawText(e.Graphics, e.Header.Text, T.Small,
                new Rectangle(e.Bounds.X + 8, e.Bounds.Y, e.Bounds.Width - 8, e.Bounds.Height),
                T.Dim, TextFormatFlags.VerticalCenter | TextFormatFlags.Left | TextFormatFlags.EndEllipsis);
            using (Pen p = new Pen(T.Border))
            {
                e.Graphics.DrawLine(p, e.Bounds.Left, e.Bounds.Bottom - 1, e.Bounds.Right, e.Bounds.Bottom - 1);
                e.Graphics.DrawLine(p, e.Bounds.Right - 1, e.Bounds.Top + 4, e.Bounds.Right - 1, e.Bounds.Bottom - 4);
            }
        }

        protected override void OnDrawItem(DrawListViewItemEventArgs e)
        {
            bool sel = (e.State & ListViewItemStates.Selected) != 0;
            Color bg = sel ? T.Sel : (e.ItemIndex % 2 == 0 ? T.Card2 : T.Zebra);
            using (SolidBrush b = new SolidBrush(bg))
                e.Graphics.FillRectangle(b, e.Bounds);
        }

        protected override void OnDrawSubItem(DrawListViewSubItemEventArgs e)
        {
            if (e.Item == null) return;
            bool sel = (e.ItemState & ListViewItemStates.Selected) != 0;

            Color c = T.Text;
            string text = e.SubItem.Text;
            if (e.ColumnIndex == 0) c = sel ? T.Accent : T.Text;
            if (text.StartsWith("@")) { c = T.Accent2; text = text.Substring(1); }
            else if (text.StartsWith("!")) { c = T.Bad; text = text.Substring(1); }
            else if (text.StartsWith("~")) { c = T.Warn; text = text.Substring(1); }
            else if (text.StartsWith("-")) { c = T.Dim2; text = text.Substring(1); }

            TextRenderer.DrawText(e.Graphics, text, T.Ui,
                new Rectangle(e.Bounds.X + 8, e.Bounds.Y, e.Bounds.Width - 10, e.Bounds.Height), c,
                TextFormatFlags.VerticalCenter | TextFormatFlags.Left | TextFormatFlags.EndEllipsis);
        }
    }

    class GlowProgress : Control
    {
        int _val, _max = 1000;
        public int Maximum { get { return _max; } set { _max = Math.Max(1, value); Invalidate(); } }
        public int Value { get { return _val; } set { _val = Math.Max(0, Math.Min(_max, value)); Invalidate(); } }

        public GlowProgress()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = T.Card;
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            Rectangle r = new Rectangle(0, 0, Width - 1, Height - 1);
            T.FillRound(g, r, Height / 2, T.Track);
            T.StrokeRound(g, r, Height / 2, T.Border, 1f);
            if (_val <= 0) return;
            int w = (int)((Width - 2) * (double)_val / _max);
            if (w < 4) w = 4;
            using (GraphicsPath clip = T.Round(r, Height / 2))
            {
                Region old = g.Clip;
                g.SetClip(clip, CombineMode.Intersect);
                using (LinearGradientBrush lb = new LinearGradientBrush(
                    new Rectangle(0, 0, Math.Max(2, Width), Height), T.Accent, T.Accent2, LinearGradientMode.Horizontal))
                    g.FillRectangle(lb, 1, 1, w, Height - 2);
                using (SolidBrush glow = new SolidBrush(Color.FromArgb(150, T.Accent2)))
                    g.FillRectangle(glow, Math.Max(1, w - 3), 1, 3, Height - 2);
                g.Clip = old;
            }
        }
    }

    class Spark : Control
    {
        public List<double> Data = new List<double>();

        public Spark()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = T.Card;
        }

        public void Push(double v) { Data.Add(v); if (Data.Count > 120) Data.RemoveAt(0); Invalidate(); }
        public void Clear() { Data.Clear(); Invalidate(); }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            Rectangle r = new Rectangle(0, 0, Width - 1, Height - 1);
            if (Data.Count < 2)
            {
                using (Pen bp = new Pen(T.Sep))
                    g.DrawLine(bp, 6, r.Height - 7, r.Width - 6, r.Height - 7);
                return;
            }
            T.FillRound(g, r, (int)(8 * T.Scale), T.Track);
            using (Pen gp = new Pen(T.GridLine))
                for (int i = 1; i < 3; i++)
                    g.DrawLine(gp, 6, r.Height * i / 3, r.Width - 6, r.Height * i / 3);
            if (Data.Count < 2) return;
            double max = 1;
            for (int i = 0; i < Data.Count; i++) if (Data[i] > max) max = Data[i];
            PointF[] pts = new PointF[Data.Count];
            float stepX = (float)(Width - 12) / Math.Max(1, Data.Count - 1);
            for (int i = 0; i < Data.Count; i++)
            {
                float y = (float)(Height - 6 - (Data[i] / max) * (Height - 12));
                pts[i] = new PointF(6 + i * stepX, y);
            }
            GraphicsPath area = new GraphicsPath();
            area.AddLines(pts);
            area.AddLine(pts[pts.Length - 1].X, Height - 4, pts[0].X, Height - 4);
            area.CloseFigure();
            using (LinearGradientBrush ab = new LinearGradientBrush(r, Color.FromArgb(110, T.Accent), Color.FromArgb(8, T.Accent), LinearGradientMode.Vertical))
                g.FillPath(ab, area);
            area.Dispose();
            using (Pen lp = new Pen(T.Accent, 1.8f)) g.DrawLines(lp, pts);
        }
    }

    // ============================ 标签栏 ============================
    class TabBar : Control
    {
        public string[] Items = new string[0];
        public int Selected = 0;
        int hover = -1;
        public event EventHandler Changed;

        public TabBar()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = T.Bg;
            Cursor = Cursors.Hand;
        }

        int TabW { get { return Math.Max(1, (int)(116 * T.Scale)); } }

        protected override void OnMouseMove(MouseEventArgs e)
        {
            int idx = e.X / TabW;
            if (idx >= Items.Length) idx = -1;
            if (idx != hover) { hover = idx; Invalidate(); }
            base.OnMouseMove(e);
        }

        protected override void OnMouseLeave(EventArgs e) { hover = -1; Invalidate(); base.OnMouseLeave(e); }

        protected override void OnMouseDown(MouseEventArgs e)
        {
            int idx = e.X / TabW;
            if (idx >= 0 && idx < Items.Length && idx != Selected)
            {
                Selected = idx;
                Invalidate();
                if (Changed != null) Changed(this, EventArgs.Empty);
            }
            base.OnMouseDown(e);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));
            using (Pen p = new Pen(T.Border))
                g.DrawLine(p, 0, Height - 1, Width, Height - 1);

            int w = TabW;
            for (int i = 0; i < Items.Length; i++)
            {
                Rectangle r = new Rectangle(i * w, 0, w, Height);
                bool sel = i == Selected;
                Color c = sel ? T.Text : (i == hover ? T.Dim : T.Dim2);
                TextRenderer.DrawText(g, Items[i], sel ? T.Title : T.Ui, r, c,
                    TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter);
                if (sel)
                {
                    int bh = Math.Max(2, (int)(3 * T.Scale));
                    Rectangle bar = new Rectangle(i * w + (int)(20 * T.Scale), Height - bh - 1, w - (int)(40 * T.Scale), bh);
                    T.FillRound(g, bar, bh, T.Accent);
                }
            }
        }
    }

    // ============================ 仓库列表（自绘） ============================
    class RepoList : Control
    {
        public List<Repo> Items = new List<Repo>();
        public int Selected = -1;
        public event EventHandler SelectChanged;
        public event Action<int, string> ItemAction;

        int scroll;
        int hoverRow = -1, hoverBtn = -1;
        bool dragging;
        int dragY, dragStart;

        public string EmptyTitle = "还没有内容";
        public string EmptyHint = "";

        public RepoList()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            BackColor = T.Bg;
            Cursor = Cursors.Hand;
        }

        int RowH { get { return (int)(128 * T.Scale); } }
        int Gap { get { return (int)(10 * T.Scale); } }
        int Pad { get { return (int)(16 * T.Scale); } }
        int BtnW { get { return (int)(62 * T.Scale); } }
        int BtnH { get { return (int)(28 * T.Scale); } }

        public void SetItems(List<Repo> list)
        {
            Items = list ?? new List<Repo>();
            scroll = 0;
            Selected = Items.Count > 0 ? 0 : -1;
            Invalidate();
            if (SelectChanged != null) SelectChanged(this, EventArgs.Empty);
        }

        public Repo Current { get { return Selected >= 0 && Selected < Items.Count ? Items[Selected] : null; } }
        int ContentH { get { return Items.Count * (RowH + Gap) + Gap; } }

        void ClampScroll()
        {
            int max = Math.Max(0, ContentH - Height);
            if (scroll > max) scroll = max;
            if (scroll < 0) scroll = 0;
        }

        int IndexAt(int y)
        {
            int yy = y + scroll - Gap;
            if (yy < 0) return -1;
            int idx = yy / (RowH + Gap);
            if (idx < 0 || idx >= Items.Count) return -1;
            if (yy - idx * (RowH + Gap) > RowH) return -1;
            return idx;
        }

        Rectangle RowRect(int i)
        {
            return new Rectangle(0, Gap + i * (RowH + Gap) - scroll, Math.Max(50, Width - (int)(10 * T.Scale)), RowH);
        }

        Rectangle[] BtnRects(int i)
        {
            Rectangle r = RowRect(i);
            int gap = (int)(8 * T.Scale);
            int y = r.Bottom - BtnH - (int)(14 * T.Scale);
            int x = r.Right - Pad - BtnW * 3 - gap * 2;
            return new Rectangle[]
            {
                new Rectangle(x, y, BtnW, BtnH),
                new Rectangle(x + BtnW + gap, y, BtnW, BtnH),
                new Rectangle(x + (BtnW + gap) * 2, y, BtnW, BtnH)
            };
        }

        Rectangle FavRect(int i)
        {
            Rectangle r = RowRect(i);
            int sz = (int)(26 * T.Scale);
            return new Rectangle(r.Right - Pad - sz, r.Top + (int)(12 * T.Scale), sz, sz);
        }

        protected override void OnMouseWheel(MouseEventArgs e)
        {
            scroll -= e.Delta / 120 * (RowH + Gap);
            ClampScroll();
            Invalidate();
            base.OnMouseWheel(e);
        }

        protected override void OnMouseMove(MouseEventArgs e)
        {
            if (dragging)
            {
                scroll = dragStart - (e.Y - dragY);
                ClampScroll();
                Invalidate();
                return;
            }
            int idx = IndexAt(e.Y);
            int btn = -1;
            if (idx >= 0)
            {
                Rectangle[] bs = BtnRects(idx);
                for (int i = 0; i < bs.Length; i++) if (bs[i].Contains(e.Location)) { btn = i; break; }
                if (btn < 0 && FavRect(idx).Contains(e.Location)) btn = 3;
            }
            if (idx != hoverRow || btn != hoverBtn) { hoverRow = idx; hoverBtn = btn; Invalidate(); }
            base.OnMouseMove(e);
        }

        protected override void OnMouseLeave(EventArgs e) { hoverRow = -1; hoverBtn = -1; Invalidate(); base.OnMouseLeave(e); }

        protected override void OnMouseDown(MouseEventArgs e)
        {
            int idx = IndexAt(e.Y);
            if (idx >= 0)
            {
                Rectangle[] bs = BtnRects(idx);
                if (bs[0].Contains(e.Location)) { Fire(idx, "detail"); return; }
                if (bs[1].Contains(e.Location)) { Fire(idx, "open"); return; }
                if (bs[2].Contains(e.Location)) { Fire(idx, "download"); return; }
                if (FavRect(idx).Contains(e.Location)) { Fire(idx, "fav"); return; }
                if (Selected != idx)
                {
                    Selected = idx;
                    Invalidate();
                    if (SelectChanged != null) SelectChanged(this, EventArgs.Empty);
                }
            }
            dragging = true;
            dragY = e.Y;
            dragStart = scroll;
            base.OnMouseDown(e);
        }

        protected override void OnMouseUp(MouseEventArgs e)
        {
            if (dragging && Math.Abs(e.Y - dragY) > 4) { }
            dragging = false;
            base.OnMouseUp(e);
        }

        void Fire(int idx, string act)
        {
            if (ItemAction != null) ItemAction(idx, act);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.Clear(T.BgOf(Parent));

            if (Items.Count == 0)
            {
                int cx = Width / 2;
                TextRenderer.DrawText(g, EmptyTitle, T.Title, new Rectangle(0, Height / 2 - (int)(40 * T.Scale), Width, (int)(28 * T.Scale)),
                    T.Dim, TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter);
                TextRenderer.DrawText(g, EmptyHint, T.Small, new Rectangle(0, Height / 2, Width, (int)(60 * T.Scale)),
                    T.Dim2, TextFormatFlags.HorizontalCenter | TextFormatFlags.Top);
                return;
            }

            int radius = (int)(10 * T.Scale);
            for (int i = 0; i < Items.Count; i++)
            {
                Rectangle r = RowRect(i);
                if (r.Bottom < 0) continue;
                if (r.Top > Height) break;

                bool sel = i == Selected;
                bool hov = i == hoverRow;
                T.FillRound(g, r, radius, sel ? T.CardHi : (hov ? T.RowHover : T.Card));
                T.StrokeRound(g, r, radius, sel ? T.BorderHi : T.Border, sel ? 1.6f : 1f);

                Repo rp = Items[i];
                int left = r.X + Pad;
                int right = r.Right - Pad;

                TextRenderer.DrawText(g, rp.Owner + " / " + rp.Name, T.Title,
                    new Point(left, r.Top + (int)(11 * T.Scale)), sel ? T.Accent : T.Text);

                Rectangle fav = FavRect(i);
                bool isFav = Store.IsFav(rp.Full);
                TextRenderer.DrawText(g, isFav ? "★" : "☆", T.Title, fav,
                    isFav ? T.Warn : (hoverRow == i && hoverBtn == 3 ? T.Warn : T.Dim2),
                    TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter);

                string meta = "★ " + rp.StarsText + "     ⑂ " + rp.ForksText
                    + (rp.Lang.Length > 0 ? "     ● " + rp.Lang : "")
                    + (rp.Pushed > DateTime.MinValue ? "     " + rp.Ago() : "");
                Rectangle metaR = new Rectangle(left + (int)(330 * T.Scale), r.Top + (int)(14 * T.Scale),
                    Math.Max(60, right - left - (int)(390 * T.Scale)), (int)(20 * T.Scale));
                TextRenderer.DrawText(g, meta, T.Small, metaR, T.Dim,
                    TextFormatFlags.Right | TextFormatFlags.VerticalCenter | TextFormatFlags.EndEllipsis);

                string desc = rp.DescZh.Length > 0 ? rp.DescZh : rp.Desc;
                if (desc.Length == 0) desc = "（作者没有写简介）";
                Color dc = rp.DescZh.Length > 0 ? T.DescZh : T.Dim;
                int descW = Math.Max(120, right - left - (int)(210 * T.Scale));
                int lineH = Math.Max(14, TextRenderer.MeasureText("汉", T.Ui).Height);
                int maxH = lineH * 2;
                desc = FitLines(desc, T.Ui, descW, maxH);
                TextRenderer.DrawText(g, desc, T.Ui,
                    new Rectangle(left, r.Top + (int)(42 * T.Scale), descW, maxH), dc,
                    TextFormatFlags.WordBreak | TextFormatFlags.Left | TextFormatFlags.EndEllipsis);

                string tag = Store.InstalledTag(rp.Full);
                string bottom = (tag != null ? "@已装 " + tag + "     " : "") + rp.Full
                    + (rp.License.Length > 0 ? "     " + rp.License : "");
                TextRenderer.DrawText(g, bottom, T.Small,
                    new Rectangle(left, r.Bottom - (int)(36 * T.Scale), descW, (int)(22 * T.Scale)),
                    tag != null ? T.Accent2 : T.Dim2,
                    TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.EndEllipsis);

                string[] labels = new string[] { "详情", "打开", "下载" };
                Rectangle[] bs = BtnRects(i);
                for (int b = 0; b < 3; b++)
                {
                    bool isHover = hoverRow == i && hoverBtn == b;
                    bool primary = b == 2;
                    Color f = primary ? (isHover ? T.AccentHover : T.Accent) : (isHover ? T.CardHi : T.Card2);
                    Color bd = primary ? T.Accent : (isHover ? T.BorderHi : T.Border);
                    Color tx = primary ? T.OnAccent : T.Text;
                    T.FillRound(g, bs[b], (int)(6 * T.Scale), f);
                    T.StrokeRound(g, bs[b], (int)(6 * T.Scale), bd, 1f);
                    TextRenderer.DrawText(g, labels[b], T.Ui, bs[b], tx,
                        TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter);
                }
            }

            if (ContentH > Height)
            {
                int thumbH = Math.Max(30, (int)((double)Height * Height / ContentH));
                int maxScroll = ContentH - Height;
                int thumbY = maxScroll <= 0 ? 0 : (int)((double)scroll / maxScroll * (Height - thumbH));
                Rectangle thumb = new Rectangle(Width - (int)(5 * T.Scale), thumbY, Math.Max(3, (int)(4 * T.Scale)), thumbH);
                T.FillRound(g, thumb, 2, Color.FromArgb(90, T.Dim));
            }
        }

        // 把一个长文本裁到“最多这么多高度（几行）”以内，避免压到下面的行
        public static string FitLines(string s, Font f, int w, int maxH)
        {
            if (s == null || s.Length == 0) return "";
            Size sz = TextRenderer.MeasureText(s, f, new Size(Math.Max(40, w), 0), TextFormatFlags.WordBreak);
            if (sz.Height <= maxH) return s;
            int lo = 0, hi = s.Length;
            while (lo < hi)
            {
                int mid = (lo + hi + 1) / 2;
                Size t = TextRenderer.MeasureText(s.Substring(0, mid) + "…", f, new Size(Math.Max(40, w), 0), TextFormatFlags.WordBreak);
                if (t.Height <= maxH) lo = mid; else hi = mid - 1;
            }
            if (lo <= 1) return "…";
            return s.Substring(0, lo).TrimEnd() + "…";
        }
    }

    // ============================ 详情面板 ============================
    class DetailPanel : Card
    {
        public Label NameLbl = new Label();
        public Label Owner = new Label();
        public Label Stats = new Label();
        public Label Desc = new Label();
        public Label Extra = new Label();
        public Label ReadmeTitle = new Label();
        public Label Readme = new Label();
        public Label Installed = new Label();
        public FlatBtn BtnOpen = new FlatBtn();
        public FlatBtn BtnCopy = new FlatBtn();
        public FlatBtn BtnDown = new FlatBtn();
        public FlatBtn BtnReadme = new FlatBtn();
        public FlatBtn BtnReadmeWeb = new FlatBtn();
        public FlatBtn BtnFav = new FlatBtn();
        public Repo Cur;

        public DetailPanel()
        {
            Label[] ls = new Label[] { NameLbl, Owner, Stats, Desc, Extra, ReadmeTitle, Readme, Installed };
            for (int i = 0; i < ls.Length; i++)
            {
                ls[i].BackColor = T.Card;
                ls[i].ForeColor = T.Text;
                ls[i].Font = T.Ui;
                ls[i].AutoSize = false;
                Controls.Add(ls[i]);
            }
        }

        public void Clear()
        {
            Cur = null;
            NameLbl.Text = "还没有选中仓库";
            NameLbl.ForeColor = T.Dim;
            Owner.Text = "";
            Stats.Text = "";
            Desc.Text = "在左侧点一行，这里会显示星标、语言、许可和中文简介，并可直接翻译或下载。";
            Desc.ForeColor = T.Dim2;
            Extra.Text = "";
            ReadmeTitle.Text = "";
            Readme.Text = "";
            Installed.Text = "";
            BtnReadme.Visible = false;
            BtnReadmeWeb.Visible = false;
        }

        public void ShowRepo(Repo r)
        {
            Cur = r;
            if (r == null) { Clear(); return; }
            NameLbl.ForeColor = T.Text;
            NameLbl.Text = r.Name;
            NameLbl.Font = T.Title;
            Owner.Text = r.Owner + "   ·   " + r.Full;
            Stats.Text = "★ " + r.StarsText + "    ⑂ " + r.ForksText + "    ◉ " + (r.Lang.Length > 0 ? r.Lang : "未标注")
                + (r.License.Length > 0 ? "    § " + r.License : "") + (r.Pushed > DateTime.MinValue ? "    " + r.Ago() : "");
            Desc.Text = r.DescZh.Length > 0 ? r.DescZh : r.Desc;
            Desc.ForeColor = r.DescZh.Length > 0 ? T.Text : T.Dim;
            Extra.Text = (r.Topics.Length > 0 ? "标签：" + r.Topics : "") + (r.Archived ? "   [已归档]" : "");
            string tag = Store.InstalledTag(r.Full);
            Installed.Text = tag != null ? "本机下载过：" + tag : "";
            Installed.ForeColor = T.Accent2;
            BtnFav.Text = Store.IsFav(r.Full) ? "★ 已收藏" : "☆ 收藏";
            ReadmeTitle.Text = "简介（点右侧按钮读取并翻译）";
            Readme.Text = "";
            Readme.ForeColor = T.Dim2;
            BtnReadme.Visible = true;
            BtnReadmeWeb.Visible = true;
        }

        public void ApplyFonts()
        {
            NameLbl.Font = T.Title;
            Owner.Font = T.Small;
            Stats.Font = T.Small;
            Installed.Font = T.Small;
            Desc.Font = T.Ui;
            Extra.Font = T.Small;
            ReadmeTitle.Font = T.Small;
            Readme.Font = T.Ui;
        }

        public void ApplyTheme()
        {
            BackColor = T.Bg;
            Label[] ls = new Label[] { NameLbl, Owner, Stats, Desc, Extra, ReadmeTitle, Readme, Installed };
            for (int i = 0; i < ls.Length; i++) ls[i].BackColor = T.Card;
            Owner.ForeColor = T.Dim;
            Stats.ForeColor = T.Dim;
            Extra.ForeColor = T.Dim2;
            ReadmeTitle.ForeColor = T.Dim2;
            Readme.ForeColor = T.Dim2;
            Installed.ForeColor = T.Accent2;
            if (Cur == null) { NameLbl.ForeColor = T.Dim; Desc.ForeColor = T.Dim2; }
            else
            {
                NameLbl.ForeColor = T.Text;
                Desc.ForeColor = Cur.DescZh.Length > 0 ? T.Text : T.Dim;
            }
            ApplyFonts();
            Invalidate(true);
        }
    }

    // ============================ 主窗体 ============================
    class MainForm : Form
    {
        class Item { public Control C; public int X, Y, W, H, DesignFont = -1; public int Role = 0; }

        readonly List<Item> items = new List<Item>();
        float s = 1f;
        int ox, oy;
        bool laid;
        bool built;
        bool themeBusy;
        bool histPicked;
        int transScope = 1;

        int S(int v) { return (int)Math.Round(v * s); }

        static int RoleOf(Color c)
        {
            if (c == T.Dim) return 1;
            if (c == T.Dim2) return 2;
            if (c == T.Accent) return 3;
            if (c == T.Accent2) return 4;
            if (c == T.Bad) return 5;
            if (c == T.Warn) return 6;
            return 0;
        }

        static Color RoleColor(int role)
        {
            if (role == 1) return T.Dim;
            if (role == 2) return T.Dim2;
            if (role == 3) return T.Accent;
            if (role == 4) return T.Accent2;
            if (role == 5) return T.Bad;
            if (role == 6) return T.Warn;
            return T.Text;
        }

        void Put(Control c, Control parent, int x, int y, int w, int h)
        {
            if (parent == null) Controls.Add(c); else parent.Controls.Add(c);
            Label lb = c as Label;
            int role = 0;
            if (lb != null) { lb.BackColor = T.BgOf(parent); role = RoleOf(lb.ForeColor); }
            items.Add(new Item { C = c, X = x, Y = y, W = w, H = h, DesignFont = -1, Role = role });
        }

        void Put(Control c, Control parent, int x, int y, int w, int h, Fs f)
        {
            Put(c, parent, x, y, w, h);
            items[items.Count - 1].DesignFont = (int)f;
        }

        static void Dbg(string msg) { }

        void ApplyLayout()
        {
            for (int i = 0; i < items.Count; i++)
            {
                Item it = items[i];
                bool onForm = it.C.Parent == this;
                it.C.SetBounds(S(it.X) + (onForm ? ox : 0), S(it.Y) + (onForm ? oy : 0), S(it.W), S(it.H));
                if (!(it.C is PictureBox)) it.C.Font = T.Get(it.DesignFont >= 0 ? it.DesignFont : 0);
            }
            lvFiles.FitColumns();
            lvChannels.FitColumns();
            listHist.FitColumns();
            tabs.SetBounds(S(20) + ox, S(76) + oy, S(1460), S(42));
            inSearch.RefreshCue();
            inUrl.RefreshCue();
            inSave.RefreshCue();
            inKey.RefreshCue();
            inToken.RefreshCue();
            detailSearch.ApplyFonts();
            detailTrend.ApplyFonts();
        }

        void ApplyTheme()
        {
            if (!built) return;
            Look.ApplyAccent();
            BackColor = T.Bg;
            ForeColor = T.Text;
            Font = T.Ui;
            if (pageHost != null) pageHost.BackColor = T.Bg;
            for (int i = 0; i < pages.Length; i++) if (pages[i] != null) pages[i].BackColor = T.Bg;
            for (int i = 0; i < items.Count; i++)
            {
                Item it = items[i];
                Label lb = it.C as Label;
                if (lb != null)
                {
                    lb.BackColor = T.BgOf(lb.Parent);
                    lb.ForeColor = RoleColor(it.Role);
                    continue;
                }
                Card cd = it.C as Card;
                if (cd != null) { cd.BackColor = T.Card; continue; }
            }
            logo.BackColor = T.Bg;
            lvFiles.ApplyTheme();
            lvChannels.ApplyTheme();
            listHist.ApplyTheme();
            inSearch.ApplyTheme();
            inUrl.ApplyTheme();
            inSave.ApplyTheme();
            inKey.ApplyTheme();
            inToken.ApplyTheme();
            inBaiduId.ApplyTheme();
            inBaiduKey.ApplyTheme();
            detailSearch.ApplyTheme();
            detailTrend.ApplyTheme();
            detailSearch.ApplyFonts();
            detailTrend.ApplyFonts();
            btnTheme.Text = T.Dark ? "☾" : "☀";
            themeBusy = true;
            cboTheme.SelectedIndex = themeMode == "auto" ? 2 : (T.Dark ? 0 : 1);
            cboAccent.SelectedIndex = Look.Accent == "blue" ? 1 : (Look.Accent == "purple" ? 2 : 0);
            themeBusy = false;
            inProxy.Text = NetSetup.ProxyUrl;
            Invalidate(true);
        }

        void SetTheme(bool dark, bool save)
        {
            if (themeBusy) return;
            themeBusy = true;
            try
            {
                bool changed = T.Dark != dark;
                if (changed) T.SetTheme(dark);
                ApplyTheme();
                if (changed) ApplyLayout();
                if (save) SaveCfg();
                if (changed) SetStatus(dark ? "已切换到深色主题" : "已切换到浅色主题");
            }
            finally { themeBusy = false; }
        }

        void RecalcScale()
        {
            if (!built) return;
            int cw = ClientSize.Width, ch = ClientSize.Height;
            if (cw < 60 || ch < 60) return;
            float ns = Math.Min((float)cw / 1500f, (float)ch / 820f);
            if (ns < 0.7f) ns = 0.7f;
            if (ns > 3f) ns = 3f;
            if (laid && Math.Abs(ns - s) < 0.004f) return;
            s = ns;
            T.Init(s);
            ox = (cw - S(1500)) / 2;
            oy = (ch - S(820)) / 2;
            Font = T.Ui;
            ApplyLayout();
            laid = true;
            Invalidate(true);
        }

        protected override void OnResize(EventArgs e)
        {
            base.OnResize(e);
            if (WindowState == FormWindowState.Minimized) return;
            RecalcScale();
        }

        // ---------------- 控件 ----------------
        PictureBox logo = new PictureBox();
        Label appName = new Label();
        Label appSub = new Label();
        InputBox inSearch = new InputBox();
        FlatBtn btnSearch = new FlatBtn();
        TabBar tabs = new TabBar();
        Panel pageHost = new Panel();
        Panel[] pages = new Panel[5];

        Label lblSearchInfo = new Label();
        Sel cboSort = new Sel();
        FlatCheck chkFav = new FlatCheck();
        RepoList listSearch = new RepoList();
        DetailPanel detailSearch = new DetailPanel();

        Label lblTrendInfo = new Label();
        Sel cboLang = new Sel();
        Sel cboSince = new Sel();
        FlatBtn btnTrend = new FlatBtn();
        RepoList listTrend = new RepoList();
        DetailPanel detailTrend = new DetailPanel();

        InputBox inUrl = new InputBox();
        FlatBtn btnPaste = new FlatBtn();
        FlatBtn btnParse = new FlatBtn();
        Label lblVer = new Label();
        Sel cboVer = new Sel();
        Label lblPlat = new Label();
        Sel cboFilter = new Sel();
        FlatBtn btnBest = new FlatBtn();
        DarkList lvFiles = new DarkList();
        InputBox inSave = new InputBox();
        FlatBtn btnBrowse = new FlatBtn();
        FlatBtn btnSetDefault = new FlatBtn();
        Label lblSpace = new Label();
        DarkList lvChannels = new DarkList();
        FlatBtn btnProbe = new FlatBtn();
        FlatBtn btnReset = new FlatBtn();
        Label lblThreads = new Label();
        Step numThreads = new Step();
        GlowProgress prog = new GlowProgress();
        Spark spark = new Spark();
        Label lblBig = new Label { Text = "0.0%" };
        Label lblSmall = new Label { Text = "速度 --" };
        FlatBtn btnStart = new FlatBtn();
        FlatBtn btnPause = new FlatBtn();
        FlatBtn btnCancel = new FlatBtn();
        FlatBtn btnOpen = new FlatBtn();

        InputBox inKey = new InputBox();
        Sel cboEngine = new Sel();
        Sel cboTarget = new Sel();
        Sel cboScope = new Sel();
        Sel cboTheme = new Sel();
        Sel cboAccent = new Sel();
        Sel cboFont = new Sel();
        FlatBtn btnDiag = new FlatBtn();
        FlatBtn btnNotes = new FlatBtn();
        FlatBtn btnUpdate = new FlatBtn();
        bool diagMode = false;
        bool quiet = true;
        string themeMode = "dark";
        Dictionary<string, string> updates = new Dictionary<string, string>();
        InputBox inBaiduId = new InputBox();
        InputBox inBaiduKey = new InputBox();
        FlatCheck chkAuto = new FlatCheck();
        FlatCheck chkLowQuota = new FlatCheck();
        FlatBtn btnTestKey = new FlatBtn();
        Label lblQuota = new Label();
        InputBox inToken = new InputBox();
        Label lblTokenHint = new Label();
        FlatBtn btnSaveSettings = new FlatBtn();
        FlatBtn btnClearCache = new FlatBtn();
        FlatBtn btnOpenDir = new FlatBtn();
        Label lblAbout = new Label();
        FlatBtn btnTheme = new FlatBtn();

        Label lblAcc = new Label();
        Label lblAccSub = new Label();
        FlatBtn btnLogin = new FlatBtn();
        FlatBtn btnLogout = new FlatBtn();
        FlatBtn btnPush = new FlatBtn();
        FlatBtn btnPull = new FlatBtn();
        Label lblSync = new Label();
        Sel cboHist = new Sel();
        FlatBtn btnHistClear = new FlatBtn();
        Label lblHistInfo = new Label();
        DarkList listHist = new DarkList();
        Label lblStatFav = new Label();
        Label lblStatDown = new Label();
        Label lblStatView = new Label();
        Label lblStatSearch = new Label();
        FlatBtn btnGoSearch = new FlatBtn();
        FlatBtn btnGoTrend = new FlatBtn();
        FlatBtn btnGoDown = new FlatBtn();

        Label lblStatus = new Label();
        Label lblRight = new Label();
        Label lblTopQuota = new Label();

        System.Windows.Forms.Timer timer = new System.Windows.Forms.Timer();

        Downloader dl;
        Thread dlThread;
        List<GhApi.Release> releases = new List<GhApi.Release>();
        List<KeyValuePair<string, double>> probed = new List<KeyValuePair<string, double>>();

        // v4.2：搜索筛选 + 代理 + 自动换通道
        FlatBtn btnFilter = new FlatBtn();
        InputBox inProxy = new InputBox();
        FlatBtn btnProxyTest = new FlatBtn();
        Sel cboAfter = new Sel();      // 下载完成后动作
        Sel cboLimit = new Sel();      // 限速
        FlatCheck chkClip = new FlatCheck();   // 剪贴板监听
        FlatCheck chkTray = new FlatCheck();   // 关闭时收到托盘
        NotifyIcon tray;
        System.Windows.Forms.Timer watch;
        string lastClip = "";
        int hotkeyId = 0xB001;
        FlatBtn btnBatch = new FlatBtn();
        FlatBtn btnFromClip = new FlatBtn();
        FlatBtn btnUnzip = new FlatBtn();
        List<QJob> queue = new List<QJob>();
        string forceUrl = null, forceName = null;
        string clipPending = "";
        bool closingToTray = true;
        string fLang = "", fStars = "", fPushed = "";
        int chRot = 0;        // 通道轮换起点
        int autoRetry = 0;    // 失败自动换通道次数
        string lastDigest = ""; // 当前文件期望的 SHA256（空=来源没提供）
        string savedPath = "";
        long lastBytes;
        DateTime lastTick = DateTime.Now;
        int tickCount;
        bool parsing;
        string initUrl;
        string currentQuery = "";
        int pageSize = 25;
        bool trendSender;

        public MainForm() : this(null) { }

        public MainForm(string startUrl)
        {
            initUrl = startUrl;
            ComputeInitialScale();
            // 主题 / 强调色 / 字号要在建界面之前就定下来（否则布局与字体对不上）
            string tMode = CfgRead("theme");
            if (tMode == "auto") T.SetTheme(!Look.SystemLight());
            else if (tMode == "light") T.SetTheme(false);
            else if (tMode == "dark") T.SetTheme(true);
            Look.Accent = CfgRead("accent");
            if (Look.Accent.Length == 0) Look.Accent = "cyan";
            T.SetTheme(T.Dark);
            Look.ApplyAccent();
            string fMode = CfgRead("font");
            if (fMode == "0") s *= 0.94f;
            else if (fMode == "2") s *= 1.07f;
            T.Init(s);
            BuildUi();
            LoadCfg();
            Wire();
            HookList();
            timer.Interval = 500;
            timer.Tick += delegate { OnTick(); };
            timer.Start();
            SetupTray();
            StartWatch();
            Shown += delegate { ApplyTheme(); };

            if (!string.IsNullOrEmpty(initUrl))
            {
                inUrl.Text = initUrl;
                SelectTab(2);
                Shown += delegate { ParseAsync(); };
            }
            else SelectTab(0);

            string autoQ = Environment.GetEnvironmentVariable("FG_Q");
            if (!string.IsNullOrEmpty(autoQ))
            {
                inSearch.Text = autoQ;
                SelectTab(0);
                Shown += delegate { DoSearch(); };
            }

            string tabEnv = Environment.GetEnvironmentVariable("FG_TAB");
            int tn;
            if (!string.IsNullOrEmpty(tabEnv) && int.TryParse(tabEnv, out tn) && tn >= 0 && tn < 5) SelectTab(tn);

            if (Environment.GetEnvironmentVariable("FG_LOGIN") == "1")
            {
                SelectTab(3);
                Shown += delegate { LoginAsync(); };
            }

            if (Environment.GetEnvironmentVariable("FG_FILTER") == "1")
            {
                SelectTab(0);
                Shown += delegate { ShowFilter(); };
            }

            // 测试钩子：直接走一次剪贴板解析
            if (Environment.GetEnvironmentVariable("FG_CLIP") == "1")
                Shown += delegate { lastClip = ""; ParseClipboard(true); };

            // 测试钩子：批量清单直接导入
            string batchEnv = Environment.GetEnvironmentVariable("FG_BATCH");
            if (!string.IsNullOrEmpty(batchEnv))
                Shown += delegate { ImportList(batchEnv); };

            // 测试钩子：解析完成后自动开始下载
            if (Environment.GetEnvironmentVariable("FG_DL") == "1")
            {
                System.Windows.Forms.Timer ht = new System.Windows.Forms.Timer();
                ht.Interval = 1000;
                int waits = 0;
                ht.Tick += delegate
                {
                    waits++;
                    if (waits > 40) { ht.Stop(); ht.Dispose(); return; }
                    if (lvFiles.Items.Count > 0 && btnStart.Enabled)
                    {
                        ht.Stop(); ht.Dispose();
                        StartDownload();
                        int qn2;
                        if (int.TryParse(Environment.GetEnvironmentVariable("FG_QUEUE"), out qn2))
                        {
                            for (int qi = 0; qi < qn2; qi++)
                                queue.Add(new QJob { Url = CurrentTargetUrl(), Name = "" });
                            SetStatus("测试：已排队 " + qn2 + " 个");
                        }
                    }
                };
                Shown += delegate { ht.Start(); };
            }

            quiet = false;

            // 窗口比屏幕还高时（高 DPI / 小屏笔记本 / 多屏），把窗口拉回可见范围，
            // 否则设置页最下面那张卡片和「保存设置」按钮会跑到屏幕外面点不到。
            Shown += delegate
            {
                try
                {
                    Rectangle wa = Screen.FromControl(this).WorkingArea;
                    int maxW = Math.Max(600, wa.Width - 40);
                    int maxH = Math.Max(400, wa.Height - 40);
                    int w = Math.Min(Width, maxW), h = Math.Min(Height, maxH);
                    int l = Math.Min(Math.Max(Left, wa.Left), wa.Right - w);
                    int t = Math.Min(Math.Max(Top, wa.Top), wa.Bottom - h);
                    if (w != Width || h != Height || l != Left || t != Top)
                        Bounds = new Rectangle(l, t, w, h);
                    // 窗口真正显示出来后再按实际客户区算一次缩放，避免用构造期的旧尺寸排版
                    laid = false;
                    RecalcScale();
                }
                catch { }
            };

            // 启动 9 秒后静默检查已装仓库有没有新版本
            System.Windows.Forms.Timer boot = new System.Windows.Forms.Timer();
            boot.Interval = 9000;
            boot.Tick += delegate { boot.Stop(); boot.Dispose(); QuietCheckUpdates(); };
            Shown += delegate { boot.Start(); };
        }

        static string CfgRead(string key)
        {
            try
            {
                string p2 = Path.Combine(Application.StartupPath, "config.ini");
                if (!File.Exists(p2)) return "";
                foreach (string raw in File.ReadAllLines(p2, Encoding.UTF8))
                {
                    int eq = raw.IndexOf('=');
                    if (eq <= 0) continue;
                    if (raw.Substring(0, eq).Trim() == key) return raw.Substring(eq + 1).Trim();
                }
            }
            catch { }
            return "";
        }

        void ShowNotes()
        {
            string url = inUrl.Text.Trim();
            string ow, rp, tg0;
            if (!GhApi.TryParseRepo(url, out ow, out rp, out tg0)) { SetStatus("地址里没有仓库信息，读不到更新说明。"); return; }
            string tag = cboVer.Items.Count > 0 ? cboVer.Cur.Split(' ')[0] : (tg0 == null ? "" : tg0);
            if (tag.Length == 0) { SetStatus("先解析并选一个版本。"); return; }
            using (NotesForm f = new NotesForm(ow, rp, tag)) f.ShowDialog(this);
        }

        void ShowReadmeWeb(DetailPanel d)
        {
            if (d.Cur == null) { SetStatus("先选一个仓库。"); return; }
            using (ReadmeForm f = new ReadmeForm(d.Cur.Full, d.Cur.DefaultBranch)) f.ShowDialog(this);
        }

        void ShowUpdates()
        {
            List<string> repos = new List<string>();
            foreach (string line in Store.LoadList(Store.InstPath))
            {
                string[] p2 = line.Split('\t');
                if (p2.Length >= 1 && p2[0].IndexOf('/') > 0) repos.Add(p2[0]);
            }
            if (repos.Count == 0) { SetStatus("还没有已装记录：下载过某个仓库的文件后才会记在这里。"); return; }
            using (UpdateForm f = new UpdateForm(repos))
            {
                f.ShowDialog(this);
                if (f.OpenDownload && f.Pick.Length > 0)
                {
                    inUrl.Text = "https://github.com/" + f.Pick + "/releases";
                    SelectTab(2);
                    SetStatus("已带入 " + f.Pick + "，正在解析最新版…");
                    ParseAsync();
                }
            }
        }

        void QuietCheckUpdates()
        {
            List<string> repos = new List<string>();
            foreach (string line in Store.LoadList(Store.InstPath))
            {
                string[] p2 = line.Split('\t');
                if (p2.Length >= 1 && p2[0].IndexOf('/') > 0) repos.Add(p2[0]);
                if (repos.Count >= 6) break;
            }
            if (repos.Count == 0) return;
            ThreadPool.QueueUserWorkItem(delegate
            {
                Dictionary<string, string> found = new Dictionary<string, string>();
                for (int i = 0; i < repos.Count; i++)
                {
                    string[] p2 = repos[i].Split('/');
                    if (p2.Length < 2) continue;
                    string err;
                    string tag = GhApi.LatestTag(p2[0], p2[1], "", out err);
                    if (tag == null) continue;
                    string inst = Store.InstalledTag(repos[i]);
                    if (inst == null || !string.Equals(inst, tag, StringComparison.OrdinalIgnoreCase))
                        found[repos[i]] = tag;
                }
                if (found.Count == 0) return;
                try
                {
                    BeginInvoke((Action)delegate
                    {
                        updates = found;
                        btnUpdate.Text = "检查更新 · 可升级 " + found.Count;
                        btnUpdate.Primary = true;
                        try
                        {
                            if (tray != null)
                                tray.ShowBalloonTip(2500, "有新版本", found.Count + " 个已装仓库可升级，去「我的」页看看", ToolTipIcon.Info);
                        }
                        catch { }
                    });
                }
                catch { }
            });
        }

        void ComputeInitialScale()
        {
            float dpi = 1f;
            try { using (Graphics g = Graphics.FromHwnd(IntPtr.Zero)) dpi = g.DpiX / 96f; } catch { dpi = 1f; }
            if (dpi < 1f) dpi = 1f;
            float fitH = 1f, fitW = 1f;
            try
            {
                Rectangle wa = Screen.PrimaryScreen.WorkingArea;
                fitH = (wa.Height - 80f) / 820f;
                fitW = (wa.Width - 90f) / 1500f;
            }
            catch { }
            s = Math.Min(dpi, Math.Min(fitH, fitW));
            if (s < 0.8f) s = 0.8f;
            if (s > 1.3f) s = 1.3f;
        }

        string ExeDir { get { return Path.GetDirectoryName(Application.ExecutablePath); } }
        string CfgPath { get { return Path.Combine(ExeDir, "config.ini"); } }
        string MirrorsPath { get { return Path.Combine(ExeDir, "mirrors.txt"); } }

        protected override void OnPaintBackground(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            Rectangle r = ClientRectangle;
            if (r.Width <= 0 || r.Height <= 0) return;
            using (SolidBrush b = new SolidBrush(T.Bg))
                g.FillRectangle(b, r);
            using (Pen p = new Pen(T.Sep))
                g.DrawLine(p, 0, S(76) + oy, r.Width, S(76) + oy);
        }

        // ==================== 界面搭建 ====================
        void BuildUi()
        {
            Text = "极速 GitHub  ·  搜索 / 排行 / 加速下载";
            try { Icon = new Icon(Path.Combine(ExeDir, "app.ico")); } catch { }
            AutoScaleMode = AutoScaleMode.None;
            ClientSize = new Size(S(1500), S(820));
            MinimumSize = new Size(640, 480);
            StartPosition = FormStartPosition.CenterScreen;
            BackColor = T.Bg;
            ForeColor = T.Text;
            Font = T.Ui;
            DoubleBuffered = true;
            AllowDrop = true;

            try
            {
                using (Icon ic = Icon.ExtractAssociatedIcon(Application.ExecutablePath))
                    logo.Image = ic.ToBitmap();
                logo.SizeMode = PictureBoxSizeMode.Zoom;
                logo.BackColor = T.Bg;
            }
            catch { }
            Put(logo, null, 24, 16, 40, 40);

            appName.Text = "极速 GitHub";
            appName.ForeColor = T.Text;
            Put(appName, null, 74, 12, 250, 28, Fs.Big);

            appSub.Text = "搜仓库 · 中文翻译 · 加速下载";
            appSub.ForeColor = T.Dim2;
            Put(appSub, null, 76, 44, 300, 20, Fs.Small);

            inSearch.Placeholder = "搜 GitHub 仓库：ffmpeg、obsidian、漫画、直播源…";
            Put(inSearch, null, 330, 18, 700, 40);
            btnSearch.Text = "搜索";
            btnSearch.Primary = true;
            Put(btnSearch, null, 1042, 18, 96, 40);

            btnTheme.Text = "☾";
            btnTheme.Ghost = true;
            Put(btnTheme, null, 1404, 20, 44, 36, Fs.Title);

            tabs.Items = new string[] { "搜索", "排行榜", "下载", "我的", "设置" };
            tabs.SetBounds(S(20), S(76), S(1460), S(42));
            Controls.Add(tabs);

            pageHost.BackColor = T.Bg;
            Put(pageHost, null, 20, 126, 1460, 656);

            for (int i = 0; i < 5; i++)
            {
                Panel p = new Panel();
                p.BackColor = T.Bg;
                p.Dock = DockStyle.Fill;
                p.Visible = i == 0;
                pages[i] = p;
                pageHost.Controls.Add(p);
            }

            BuildSearchPage(pages[0]);
            BuildTrendPage(pages[1]);
            BuildDownloadPage(pages[2]);
            BuildMinePage(pages[3]);
            BuildSettingsPage(pages[4]);

            lblStatus.Text = "就绪";
            lblStatus.ForeColor = T.Dim2;
            Put(lblStatus, null, 24, 788, 960, 22, Fs.Small);
            lblRight.Text = "";
            lblRight.ForeColor = T.Dim2;
            lblRight.TextAlign = ContentAlignment.MiddleRight;
            Put(lblRight, null, 900, 788, 576, 22, Fs.Small);

            lblTopQuota.Text = "";
            lblTopQuota.ForeColor = T.Dim2;
            lblTopQuota.TextAlign = ContentAlignment.MiddleRight;
            Put(lblTopQuota, null, 1150, 26, 246, 24, Fs.Small);

            inSearch.BringToFront();
            btnSearch.BringToFront();
            tabs.BringToFront();

            built = true;
            RecalcScale();
        }

        void BuildSearchPage(Panel p)
        {
            lblSearchInfo.Text = "输入关键词，回车或点“搜索”";
            lblSearchInfo.ForeColor = T.Dim;
            Put(lblSearchInfo, p, 0, 6, 620, 24);

            btnFilter.Text = "筛选";
            btnFilter.Ghost = true;
            Put(btnFilter, p, 628, 2, 64, 28);

            chkFav.Text = "只看收藏";
            Put(chkFav, p, 700, 4, 124, 26);

            cboSort.AddItems(new string[] { "按星标", "按最近更新" });
            cboSort.SelectedIndex = 0;
            Put(cboSort, p, 846, 2, 164, 28);

            Card cl = new Card();
            cl.Title = "搜索结果";
            Put(cl, p, 0, 40, 1010, 616);
            Put(listSearch, cl, 12, 44, 986, 556);
            listSearch.EmptyTitle = "搜点什么吧";
            listSearch.EmptyHint = "输入关键词回车，或试试  clash · obsidian · ffmpeg · 直播源";
            Put(detailSearch, p, 1026, 0, 434, 656);
            BuildDetail(detailSearch);
        }

        void BuildTrendPage(Panel p)
        {
            lblTrendInfo.Text = "GitHub 热门榜";
            lblTrendInfo.ForeColor = T.Dim;
            Put(lblTrendInfo, p, 0, 6, 540, 24);

            cboLang.AddItems(new string[] { "全部语言", "C#", "C++", "Go", "Java", "JavaScript", "Kotlin", "Python", "Rust", "TypeScript", "Vue", "Swift", "Shell" });
            cboLang.SelectedIndex = 0;
            Put(cboLang, p, 546, 2, 160, 28);

            cboSince.AddItems(new string[] { "今日", "本周", "本月" });
            cboSince.SelectedIndex = 1;
            Put(cboSince, p, 716, 2, 108, 28);

            btnTrend.Text = "刷新榜单";
            Put(btnTrend, p, 832, 2, 100, 28);

            Card ct = new Card();
            ct.Title = "热门榜单";
            Put(ct, p, 0, 40, 1010, 616);
            Put(listTrend, ct, 12, 44, 986, 556);
            listTrend.EmptyTitle = "热门榜还没加载";
            listTrend.EmptyHint = "点上面“刷新榜单”拉一次";
            Put(detailTrend, p, 1026, 0, 434, 656);
            BuildDetail(detailTrend);
        }

        void BuildDetail(DetailPanel d)
        {
            d.Title = "仓库详情";
            Put(d.NameLbl, d, 18, 40, 398, 28, Fs.Title);
            Put(d.Owner, d, 18, 68, 398, 20, Fs.Small);
            Put(d.Stats, d, 18, 90, 398, 20, Fs.Small);
            Put(d.Installed, d, 18, 110, 398, 20, Fs.Small);
            Put(d.Desc, d, 18, 134, 398, 76);
            Put(d.Extra, d, 18, 212, 398, 34, Fs.Small);
            Put(d.ReadmeTitle, d, 18, 250, 250, 22, Fs.Small);
            Put(d.Readme, d, 18, 274, 398, 276);

            d.BtnReadme.Text = "读简介";
            Put(d.BtnReadme, d, 258, 246, 84, 28);
            d.BtnReadmeWeb.Text = "网页版";
            d.BtnReadmeWeb.Ghost = true;
            Put(d.BtnReadmeWeb, d, 348, 246, 74, 28);
            d.BtnOpen.Text = "打开页面";
            Put(d.BtnOpen, d, 18, 560, 116, 34);
            d.BtnCopy.Text = "复制地址";
            Put(d.BtnCopy, d, 142, 560, 108, 34);
            d.BtnDown.Text = "去下载";
            d.BtnDown.Primary = true;
            Put(d.BtnDown, d, 258, 560, 96, 34);
            d.BtnFav.Text = "☆ 收藏";
            Put(d.BtnFav, d, 18, 602, 116, 34);
            d.Clear();
        }

        void BuildDownloadPage(Panel p)
        {
            Card c1 = new Card();
            c1.Title = "① 下载地址";
            Put(c1, p, 0, 0, 1460, 84);
            inUrl.Placeholder = "粘贴 GitHub 地址，或在“搜索/排行”里点“下载”自动带入";
            Put(inUrl, c1, 16, 38, 1074, 34);
            btnPaste.Text = "粘贴";
            Put(btnPaste, c1, 1082, 38, 72, 34);
            btnBatch.Text = "批量";
            Put(btnBatch, c1, 1162, 38, 72, 34);
            btnParse.Text = "解析";
            btnParse.Primary = true;
            Put(btnParse, c1, 1242, 38, 84, 34);
            btnFromClip.Text = "剪贴板解析";
            Put(btnFromClip, c1, 1334, 38, 110, 34);

            Card c2 = new Card();
            c2.Title = "② 选择版本与文件";
            Put(c2, p, 0, 92, 1460, 206);
            lblVer.Text = "版本";
            lblVer.ForeColor = T.Dim;
            Put(lblVer, c2, 16, 46, 48, 22);
            Put(cboVer, c2, 68, 42, 400, 28);
            lblPlat.Text = "平台";
            lblPlat.ForeColor = T.Dim;
            Put(lblPlat, c2, 480, 46, 48, 22);
            cboFilter.AddItems(new string[] { "只看本机可用", "全部平台", "只看 Windows", "只看 macOS", "只看 Linux" });
            cboFilter.SelectedIndex = 0;
            Put(cboFilter, c2, 532, 42, 168, 28);
            Label lAfter = new Label(); lAfter.Text = "完成后"; lAfter.ForeColor = T.Dim;
            Put(lAfter, c2, 716, 46, 60, 22);
            cboAfter.AddItems(new string[] { "什么都不做", "打开所在文件夹", "关机", "睡眠" });
            cboAfter.SelectedIndex = 0;
            Put(cboAfter, c2, 778, 42, 168, 28);
            btnNotes.Text = "更新说明";
            btnNotes.Ghost = true;
            Put(btnNotes, c2, 956, 42, 104, 28);
            btnBest.Text = "一键下最新版";
            Put(btnBest, c2, 1326, 42, 118, 28);

            lvFiles.Columns.Add("文件名", S(310));
            lvFiles.Columns.Add("平台", S(96));
            lvFiles.Columns.Add("架构", S(80));
            lvFiles.Columns.Add("大小", S(110));
            lvFiles.Columns.Add("发布日期", S(124));
            lvFiles.Columns.Add("说明", S(170));
            Put(lvFiles, c2, 16, 78, 1428, 100);

            Label tip2 = new Label();
            tip2.Text = "双击文件直接开始下载；平台和架构按文件名自动识别";
            tip2.ForeColor = T.Dim2;
            Put(tip2, c2, 16, 182, 900, 16, Fs.Small);

            Card c3 = new Card();
            c3.Title = "③ 保存位置";
            Put(c3, p, 0, 306, 900, 78);
            Put(inSave, c3, 16, 38, 460, 32);
            btnBrowse.Text = "浏览…";
            Put(btnBrowse, c3, 484, 38, 76, 32);
            btnSetDefault.Text = "设为默认";
            Put(btnSetDefault, c3, 568, 38, 92, 32);
            lblSpace.ForeColor = T.Dim2;
            lblSpace.TextAlign = ContentAlignment.MiddleRight;
            Put(lblSpace, c3, 668, 44, 216, 22, Fs.Small);

            Card c4 = new Card();
            c4.Title = "④ 通道与并发";
            Put(c4, p, 912, 306, 548, 78);
            lblThreads.Text = "并发";
            lblThreads.ForeColor = T.Dim;
            Put(lblThreads, c4, 16, 44, 48, 22);
            numThreads.Minimum = 1; numThreads.Maximum = 64; numThreads.Value = 16;
            Put(numThreads, c4, 68, 40, 84, 30);
            Label lLim = new Label(); lLim.Text = "限速"; lLim.ForeColor = T.Dim;
            Put(lLim, c4, 160, 44, 44, 22);
            cboLimit.AddItems(new string[] { "不限速", "2 MB/s", "1 MB/s", "512 KB/s", "256 KB/s", "128 KB/s" });
            cboLimit.SelectedIndex = 0;
            Put(cboLimit, c4, 206, 40, 120, 28);
            btnProbe.Text = "测速";
            Put(btnProbe, c4, 334, 40, 74, 30);
            btnReset.Text = "重置";
            Put(btnReset, c4, 416, 40, 66, 30);

            Card c5 = new Card();
            c5.Title = "通道状态";
            Put(c5, p, 0, 392, 1460, 164);
            lvChannels.Columns.Add("通道", S(230));
            lvChannels.Columns.Add("状态", S(90));
            lvChannels.Columns.Add("实测速度", S(110));
            lvChannels.Columns.Add("说明", S(400));
            btnDiag.Text = "一键诊断";
            btnDiag.Ghost = true;
            Put(btnDiag, c5, 1300, 6, 112, 26);
            Put(lvChannels, c5, 16, 42, 1428, 114);

            Card c6 = new Card();
            c6.Title = "⑤ 下载进度";
            Put(c6, p, 0, 556, 1460, 100);
            Put(prog, c6, 16, 34, 610, 14);
            lblBig.ForeColor = T.Text;
            Put(lblBig, c6, 16, 56, 296, 24, Fs.Mono);
            lblSmall.ForeColor = T.Accent;
            Put(lblSmall, c6, 320, 56, 320, 24, Fs.Mono);
            Put(spark, c6, 650, 30, 190, 54);

            btnStart.Text = "开始下载";
            btnStart.Primary = true;
            Put(btnStart, c6, 852, 36, 104, 34);
            btnPause.Text = "暂停";
            btnPause.Enabled = false;
            Put(btnPause, c6, 956, 36, 72, 34);
            btnCancel.Text = "取消";
            btnCancel.Danger = true;
            btnCancel.Enabled = false;
            Put(btnCancel, c6, 1032, 36, 68, 34);
            btnOpen.Text = "打开文件夹";
            btnOpen.Enabled = false;
            Put(btnOpen, c6, 1106, 36, 104, 34);
            btnUnzip.Text = "解压";
            btnUnzip.Enabled = false;
            Put(btnUnzip, c6, 1214, 36, 68, 34);
        }

        void BuildMinePage(Panel p)
        {
            Card ca = new Card();
            ca.Title = "账号与同步";
            Put(ca, p, 0, 0, 900, 168);
            lblAcc.Text = "未登录";
            lblAcc.ForeColor = T.Text;
            Put(lblAcc, ca, 16, 40, 620, 30, Fs.Title);
            lblAccSub.Text = "填 GitHub Token 后点「登录」，收藏 / 下载记录 / 浏览记录 / 搜索记录 会存到你账号里的私有 Gist，换电脑也能带过去。";
            lblAccSub.ForeColor = T.Dim2;
            Put(lblAccSub, ca, 16, 74, 860, 22, Fs.Small);
            btnLogin.Text = "登录 GitHub";
            btnLogin.Primary = true;
            Put(btnLogin, ca, 16, 112, 124, 36);
            btnLogout.Text = "退出";
            Put(btnLogout, ca, 148, 112, 82, 34);
            btnPush.Text = "上传记录";
            Put(btnPush, ca, 238, 112, 110, 34);
            btnPull.Text = "从账号恢复";
            Put(btnPull, ca, 356, 112, 124, 34);
            lblSync.ForeColor = T.Dim2;
            Put(lblSync, ca, 492, 118, 390, 24, Fs.Small);

            Card ch = new Card();
            ch.Title = "我的记录";
            Put(ch, p, 0, 176, 900, 480);
            cboHist.AddItems(new string[] { "下载记录", "浏览记录", "搜索记录", "收藏" });
            cboHist.SelectedIndex = 0;
            Put(cboHist, ch, 16, 40, 150, 28);
            btnHistClear.Text = "清空";
            Put(btnHistClear, ch, 176, 40, 72, 28);
            lblHistInfo.ForeColor = T.Dim2;
            Put(lblHistInfo, ch, 260, 44, 600, 22, Fs.Small);

            listHist.Columns.Add("时间", S(178));
            listHist.Columns.Add("内容", S(400));
            listHist.Columns.Add("备注", S(250));
            listHist.HeaderStyle = ColumnHeaderStyle.None;

            Label h1 = new Label(); h1.Text = "时间"; h1.ForeColor = T.Dim2;
            Put(h1, ch, 24, 72, 140, 20, Fs.Small);
            Label h2 = new Label(); h2.Text = "内容"; h2.ForeColor = T.Dim2;
            Put(h2, ch, 176, 72, 420, 20, Fs.Small);
            Label h3 = new Label(); h3.Text = "备注"; h3.ForeColor = T.Dim2;
            Put(h3, ch, 606, 72, 260, 20, Fs.Small);
            Put(listHist, ch, 16, 96, 868, 370);

            Card co = new Card();
            co.Title = "概览";
            Put(co, p, 916, 0, 544, 292);
            lblStatFav.ForeColor = T.Text;
            Put(lblStatFav, co, 20, 44, 504, 26);
            lblStatDown.ForeColor = T.Text;
            Put(lblStatDown, co, 20, 78, 504, 26);
            lblStatView.ForeColor = T.Text;
            Put(lblStatView, co, 20, 112, 504, 26);
            lblStatSearch.ForeColor = T.Text;
            Put(lblStatSearch, co, 20, 146, 504, 26);
            Label on = new Label();
            on.Text = "记录只存在本机；登录后点「上传记录」才会写到你的私有 Gist。";
            on.ForeColor = T.Dim2;
            Put(on, co, 20, 186, 504, 40, Fs.Small);
            btnUpdate.Text = "检查全部更新";
            Put(btnUpdate, co, 20, 236, 164, 34);

            Card cq = new Card();
            cq.Title = "快捷入口";
            Put(cq, p, 916, 300, 544, 156);
            btnGoSearch.Text = "去搜索";
            btnGoSearch.Primary = true;
            Put(btnGoSearch, cq, 20, 44, 140, 34);
            btnGoTrend.Text = "看排行榜";
            Put(btnGoTrend, cq, 168, 44, 140, 34);
            btnGoDown.Text = "粘贴地址下载";
            Put(btnGoDown, cq, 316, 44, 180, 34);
            Label qs = new Label();
            qs.Text = "双击记录里的条目：仓库类跳到下载页，关键词类直接再搜一次。";
            qs.ForeColor = T.Dim2;
            Put(qs, cq, 20, 92, 504, 44, Fs.Small);

            Card cp = new Card();
            cp.Title = "为什么要登录";
            Put(cp, p, 916, 464, 544, 192);
            Label ps = new Label();
            ps.Text = "· 收藏、已装版本、浏览与搜索记录会跨设备同步\n"
                + "· Token 只需勾 gist 权限（读公开库再加 public_repo）\n"
                + "· 不登录也完全能用，只是记录只留在本机\n"
                + "· Token 存在本地 config.ini，不会发到别的地方";
            ps.ForeColor = T.Dim;
            Put(ps, cp, 20, 44, 504, 140, Fs.Small);
        }

        void BuildSettingsPage(Panel p)
        {
            Card c1 = new Card();
            c1.Title = "翻译设置";
            Put(c1, p, 0, 0, 1044, 196);

            Label l1 = new Label(); l1.Text = "引擎"; l1.ForeColor = T.Dim;
            Put(l1, c1, 16, 42, 48, 22);
            cboEngine.AddItems(new string[] { "自动（省额度）", "只用 DeepL", "只用百度", "只用免费引擎", "关闭翻译" });
            cboEngine.SelectedIndex = 0;
            Put(cboEngine, c1, 68, 38, 214, 28);

            Label l2 = new Label(); l2.Text = "目标语言"; l2.ForeColor = T.Dim;
            Put(l2, c1, 300, 42, 72, 22);
            cboTarget.AddItems(new string[] { "简体中文", "繁体中文", "英文" });
            cboTarget.SelectedIndex = 0;
            Put(cboTarget, c1, 376, 38, 130, 28);

            Label l7 = new Label(); l7.Text = "翻译范围"; l7.ForeColor = T.Dim;
            Put(l7, c1, 524, 42, 72, 22);
            cboScope.AddItems(new string[] { "只翻当前详情（最省）", "详情 + 列表前 6 条", "详情 + 列表前 15 条" });
            cboScope.SelectedIndex = 1;
            Put(cboScope, c1, 600, 38, 214, 28);

            chkAuto.Text = "自动翻译列表描述";
            Put(chkAuto, c1, 16, 80, 210, 26);
            chkLowQuota.Text = "额度低自动换百度/免费";
            Put(chkLowQuota, c1, 240, 80, 280, 26);

            lblQuota.ForeColor = T.Dim;
            Put(lblQuota, c1, 16, 110, 1010, 40, Fs.Small);

            Label l4 = new Label();
            l4.Text = "省钱思路：DeepL 只用来兜底长文，列表描述尽量走百度或免费引擎；同一条译文有缓存，不重复扣额度。";
            l4.ForeColor = T.Dim2;
            Put(l4, c1, 16, 154, 1010, 34, Fs.Small);

            Card c2 = new Card();
            c2.Title = "翻译密钥";
            Put(c2, p, 0, 204, 1044, 180);
            Label l3 = new Label(); l3.Text = "DeepL 密钥"; l3.ForeColor = T.Dim;
            Put(l3, c2, 16, 42, 110, 22);
            inKey.Placeholder = "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx:fx";
            Put(inKey, c2, 16, 64, 700, 32);
            btnTestKey.Text = "查额度";
            Put(btnTestKey, c2, 724, 64, 96, 32);

            Label l8 = new Label(); l8.Text = "百度 ID"; l8.ForeColor = T.Dim;
            Put(l8, c2, 16, 106, 72, 22);
            inBaiduId.Placeholder = "百度翻译 AppID";
            Put(inBaiduId, c2, 92, 102, 220, 32);
            Label l9 = new Label(); l9.Text = "百度密钥"; l9.ForeColor = T.Dim;
            Put(l9, c2, 330, 106, 88, 22);
            inBaiduKey.Placeholder = "百度翻译密钥（免费 5 万字符/月）";
            Put(inBaiduKey, c2, 422, 102, 398, 32);

            Label l10 = new Label();
            l10.Text = "百度翻译开放平台个人版免费 5 万字符/月，国内直连最快；不填就自动用免费引擎（免密钥）。";
            l10.ForeColor = T.Dim2;
            Put(l10, c2, 16, 140, 1010, 34, Fs.Small);

            Card c3 = new Card();
            c3.Title = "GitHub 接口";
            Put(c3, p, 0, 392, 1044, 120);
            Label l5 = new Label(); l5.Text = "Token（选填）"; l5.ForeColor = T.Dim;
            Put(l5, c3, 16, 42, 180, 22);
            inToken.Placeholder = "ghp_… 或 github_pat_…（要同步就勾 gist 权限）";
            Put(inToken, c3, 16, 64, 700, 32);
            lblTokenHint.Text = "不填也能搜；未登录限流约每分钟 10 次。要跨设备同步收藏和记录，见「我的」页。";
            lblTokenHint.ForeColor = T.Dim2;
            Put(lblTokenHint, c3, 16, 102, 1010, 20, Fs.Small);

            Card c4 = new Card();
            c4.Title = "外观与其它";
            Put(c4, p, 0, 520, 1044, 136);
            Label l6 = new Label(); l6.Text = "主题"; l6.ForeColor = T.Dim;
            Put(l6, c4, 16, 42, 40, 22);
            cboTheme.AddItems(new string[] { "深色", "浅色", "跟随系统" });
            cboTheme.SelectedIndex = 0;
            Put(cboTheme, c4, 60, 38, 124, 28);

            Label lAc = new Label(); lAc.Text = "强调色"; lAc.ForeColor = T.Dim;
            Put(lAc, c4, 196, 42, 56, 22);
            cboAccent.AddItems(new string[] { "青绿", "蓝", "紫" });
            cboAccent.SelectedIndex = 0;
            Put(cboAccent, c4, 256, 38, 100, 28);

            Label lFs = new Label(); lFs.Text = "字号"; lFs.ForeColor = T.Dim;
            Put(lFs, c4, 368, 42, 40, 22);
            cboFont.AddItems(new string[] { "小", "中", "大" });
            cboFont.SelectedIndex = 1;
            Put(cboFont, c4, 412, 38, 86, 28);

            Label l11 = new Label(); l11.Text = "代理"; l11.ForeColor = T.Dim;
            Put(l11, c4, 512, 42, 44, 22);
            inProxy.Placeholder = "http://127.0.0.1:7890（留空＝跟随系统代理）";
            Put(inProxy, c4, 556, 38, 372, 32);
            btnProxyTest.Text = "测代理";
            btnProxyTest.Ghost = true;
            Put(btnProxyTest, c4, 936, 38, 88, 32);

            btnSaveSettings.Text = "保存设置";
            btnSaveSettings.Primary = true;
            Put(btnSaveSettings, c4, 16, 80, 120, 34);
            btnClearCache.Text = "清空翻译缓存";
            Put(btnClearCache, c4, 146, 80, 134, 34);
            btnOpenDir.Text = "打开程序目录";
            Put(btnOpenDir, c4, 290, 80, 134, 34);

            chkTray.Text = "关闭到托盘";
            Put(chkTray, c4, 434, 84, 132, 26);
            chkClip.Text = "监听剪贴板";
            Put(chkClip, c4, 574, 84, 132, 26);

            lblAbout.Text = AppInfo.Title + "　一键诊断 · README 渲染 · 更新检查 · 主题/强调色/字号";
            lblAbout.ForeColor = T.Dim2;
            Put(lblAbout, c4, 716, 80, 320, 40, Fs.Small);

            Card c5 = new Card();
            c5.Title = "怎么用";
            Put(c5, p, 1060, 0, 400, 656);
            Label help = new Label();
            help.Text = "① 搜索\n顶部输入关键词回车，英文命中率最高。\n点一行看右侧详情，“读简介”会译 README。\n\n"
                + "② 排行榜\n按语言 + 今日/本周/本月看热门，\n逻辑同 GitHub Trending。\n\n"
                + "③ 下载\n卡片点“下载”自动带到下载页并解析；\n也可“一键下最新版”。支持通道测速、\n多线程分片、断点续传、版本/平台筛选。\n\n"
                + "④ 我的\n收藏、下载、浏览、搜索记录都在这里，\n登录后可同步到你的私有 Gist。\n\n"
                + "⑤ 主题\n右上角 ☾ / ☀ 一键切换深/浅色，\n设置页也能改，会记住。";
            help.ForeColor = T.Dim;
            Put(help, c5, 18, 44, 366, 590);
        }


        // ==================== 事件 ====================
        void Wire()
        {
            tabs.Changed += delegate { SelectTab(tabs.Selected); };
            btnSearch.Click += delegate { DoSearch(); };
            inSearch.Box.KeyDown += delegate (object o, KeyEventArgs e)
            {
                if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; DoSearch(); }
            };
            cboSort.Changed += delegate { if (currentQuery.Length > 0 && !chkFav.Checked) DoSearch(); };
            btnFilter.Click += delegate { ShowFilter(); };
            btnProxyTest.Click += delegate { ProxyTestAsync(); };
            chkFav.CheckedChanged += delegate { if (currentQuery.Length > 0) DoSearch(); };
            btnTrend.Click += delegate { DoTrend(); };
            cboLang.Changed += delegate { if (listTrend.Items.Count > 0) DoTrend(); };
            cboSince.Changed += delegate { if (listTrend.Items.Count > 0) DoTrend(); };

            listSearch.SelectChanged += delegate { ShowDetail(detailSearch, listSearch.Current); };
            listTrend.SelectChanged += delegate { ShowDetail(detailTrend, listTrend.Current); };

            HookDetail(detailSearch);
            HookDetail(detailTrend);

            btnPaste.Click += delegate { try { if (Clipboard.ContainsText()) inUrl.Text = Clipboard.GetText().Trim(); } catch { } };
            btnParse.Click += delegate { ParseAsync(); };
        btnBatch.Click += delegate { BatchImport(); };
        btnFromClip.Click += delegate
        {
            lastClip = "";
            ParseClipboard(true);
            if (clipPending.Length == 0 && inUrl.Text.IndexOf("github.com", StringComparison.OrdinalIgnoreCase) < 0)
                SetStatus("剪贴板里没有 GitHub 地址。");
        };
        btnUnzip.Click += delegate { ExtractArchive(); };
        cboLimit.Changed += delegate { SaveCfg(); };
        cboAfter.Changed += delegate { SaveCfg(); };
        chkClip.CheckedChanged += delegate { SaveCfg(); };
        chkTray.CheckedChanged += delegate { SaveCfg(); };
            btnBest.Click += delegate { OneClickLatest(); };
            btnBrowse.Click += delegate { ChooseFolder(); };
            btnSetDefault.Click += delegate { SetDefaultDir(); };
            btnProbe.Click += delegate { ProbeAsync(); };
            btnReset.Click += delegate { ResetMirrors(); };
            btnStart.Click += delegate { StartDownload(); };
            btnPause.Click += delegate { TogglePause(); };
            btnCancel.Click += delegate { if (dl != null) { dl.Stop = true; dl.Pause = false; } };
            btnOpen.Click += delegate { OpenFolder(); };
            cboVer.Changed += delegate { FillFiles(); };
            cboFilter.Changed += delegate { FillFiles(); };
            lvFiles.DoubleClick += delegate { if (lvFiles.SelectedItems.Count > 0) StartDownload(); };
            inSave.Box.TextChanged += delegate { UpdateSpace(); };
            inUrl.Box.KeyDown += delegate (object o, KeyEventArgs e) { if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; ParseAsync(); } };

            btnTestKey.Click += delegate { CheckQuotaAsync(); };
            btnSaveSettings.Click += delegate { SaveSettings(); };
            btnClearCache.Click += delegate { ClearCache(); };
            btnOpenDir.Click += delegate { try { Process.Start("explorer.exe", "\"" + ExeDir + "\""); } catch { } };

            btnTheme.Click += delegate { SetTheme(!T.Dark, true); };
            cboTheme.Changed += delegate
        {
            if (quiet || themeBusy) return;
            int ti = cboTheme.SelectedIndex;
            themeMode = ti == 2 ? "auto" : (ti == 0 ? "dark" : "light");
            SetTheme(ti == 2 ? !Look.SystemLight() : ti == 0, true);
        };
        cboAccent.Changed += delegate
        {
            if (quiet || themeBusy) return;
            Look.Accent = cboAccent.SelectedIndex == 1 ? "blue" : (cboAccent.SelectedIndex == 2 ? "purple" : "cyan");
            ApplyTheme();
            ApplyLayout();
            SaveCfg();
            SetStatus("强调色已切换（重启后也保持）");
        };
        cboFont.Changed += delegate
        {
            if (quiet || themeBusy) return;
            SaveCfg();
            if (MessageBox.Show(this, "字号改动需要重启程序才生效，现在重启吗？", "字号",
                MessageBoxButtons.YesNo, MessageBoxIcon.Question) == DialogResult.Yes)
            {
                try { Process.Start(Application.ExecutablePath); } catch { }
                closingToTray = false;
                Close();
            }
        };
        btnDiag.Click += delegate { diagMode = true; ProbeAsync(); };
        btnNotes.Click += delegate { ShowNotes(); };
        btnUpdate.Click += delegate { ShowUpdates(); };
            cboEngine.Changed += delegate { if (built) UpdateQuotaLine(); };

            btnLogin.Click += delegate { LoginAsync(); };
            btnLogout.Click += delegate { Logout(); };
            btnPush.Click += delegate { SyncPushAsync(); };
            btnPull.Click += delegate { SyncPullAsync(); };
            cboHist.Changed += delegate { RefreshHist(); };
            btnHistClear.Click += delegate { ClearHistView(); };
            listHist.DoubleClick += delegate { OpenHistItem(); };
            btnGoSearch.Click += delegate { SelectTab(0); inSearch.Focus(); };
            btnGoTrend.Click += delegate { SelectTab(1); };
            btnGoDown.Click += delegate
            {
                SelectTab(2);
                try { if (Clipboard.ContainsText()) inUrl.Text = Clipboard.GetText().Trim(); } catch { }
                inUrl.Focus();
            };

            DragEnter += delegate (object o, DragEventArgs e)
            {
                if (e.Data.GetDataPresent(DataFormats.Text)) e.Effect = DragDropEffects.Copy;
            };
            DragDrop += delegate (object o, DragEventArgs e)
            {
                string t = (string)e.Data.GetData(DataFormats.Text);
                if (!string.IsNullOrEmpty(t)) { inUrl.Text = t.Trim(); SelectTab(2); ParseAsync(); }
            };
        }

        void HookList()
        {
            listSearch.ItemAction += delegate (int i, string a) { trendSender = false; RowAction(i, a); };
            listTrend.ItemAction += delegate (int i, string a) { trendSender = true; RowAction(i, a); };
        }

        void RowAction(int idx, string act)
        {
            RepoList list = trendSender ? listTrend : listSearch;
            DetailPanel dp = trendSender ? detailTrend : detailSearch;
            if (idx < 0 || idx >= list.Items.Count) return;
            Repo r = list.Items[idx];
            list.Selected = idx;
            list.Invalidate();
            ShowDetail(dp, r);
            if (r != null && r.Full != null && r.Full.Length > 0) Store.Log("view", r.Full, act == "download" ? "从列表下载" : "查看详情");

            if (act == "open") OpenUrl(r.Url);
            else if (act == "download") GoDownload(r);
            else if (act == "fav")
            {
                Store.ToggleFav(r.Full);
                list.Invalidate();
                dp.BtnFav.Text = Store.IsFav(r.Full) ? "★ 已收藏" : "☆ 收藏";
                SetStatus(Store.IsFav(r.Full) ? "已收藏 " + r.Full : "已取消收藏 " + r.Full);
            }
        }

        void HookDetail(DetailPanel d)
        {
            d.BtnOpen.Click += delegate { if (d.Cur != null) OpenUrl(d.Cur.Url); };
            d.BtnCopy.Click += delegate
            {
                if (d.Cur == null) return;
                try { Clipboard.SetText(d.Cur.Url); SetStatus("已复制：" + d.Cur.Url); } catch { }
            };
            d.BtnDown.Click += delegate { if (d.Cur != null) GoDownload(d.Cur); };
            d.BtnFav.Click += delegate
            {
                if (d.Cur == null) return;
                Store.ToggleFav(d.Cur.Full);
                d.BtnFav.Text = Store.IsFav(d.Cur.Full) ? "★ 已收藏" : "☆ 收藏";
                listSearch.Invalidate();
                listTrend.Invalidate();
                SetStatus(Store.IsFav(d.Cur.Full) ? "已收藏 " + d.Cur.Full : "已取消收藏 " + d.Cur.Full);
            };
            d.BtnReadme.Click += delegate { LoadReadme(d); };
        d.BtnReadmeWeb.Click += delegate { ShowReadmeWeb(d); };
        }

        // ==================== 账号 / 记录 ====================
        void ApplyAccState(string name)
        {
            bool signed = GhAccount.Login.Length > 0;
            lblAcc.Text = signed ? ("已登录　@" + GhAccount.Login) : "未登录";
            lblAcc.ForeColor = signed ? T.Accent2 : T.Text;
            items[IndexOfItem(lblAcc)].Role = signed ? 4 : 0;
            lblAccSub.Text = signed
                ? ("Token 校验通过" + (name != null && name.Length > 0 ? "（" + name + "）" : "") + "，收藏与记录可同步到你的私有 Gist。")
                : "填 GitHub Token 后点「登录」，收藏 / 下载记录 / 浏览记录 / 搜索记录 会存到你账号里的私有 Gist，换电脑也能带过去。";
            btnLogin.Text = signed ? "重新校验" : "登录 GitHub";
            lblSync.Text = signed ? "同步状态：已登录，可上传或恢复" : "";
            RefreshMine();
        }

        int IndexOfItem(Control c)
        {
            for (int i = 0; i < items.Count; i++) if (items[i].C == c) return i;
            return 0;
        }

        void LoginAsync()
        {
            string tk = inToken.Text.Trim();
            if (tk.Length < 10)
            {
                if (GhDevice.Client.Length < 5)
                {
                    // 开源版不内置 OAuth Client ID，避免泄露作者自己的 App
                    lblSync.Text = "登录需要 Token 或自建 OAuth App";
                    SetStatus("开源版没有内置 OAuth Client ID：去 github.com/settings/tokens 生成一个带 gist 权限的 Token 填到上面；"
                        + "想用设备码登录，就在 config.ini 里加一行 ghClient=你的ClientID（OAuth App 要勾 Enable Device Flow）。");
                    try { inToken.Focus(); } catch { }
                    return;
                }
                // 没有 Token 就走设备码登录（浏览器输 8 位码，不用手建 Token）
                lblSync.Text = "正在申请登录码…（网络慢时最多等 30 秒）";
                SetStatus("正在申请 GitHub 登录码…");
                ThreadPool.QueueUserWorkItem(delegate
                {
                    string err;
                    bool ok = GhDevice.Start(out err);
                    BeginInvoke((Action)delegate
                    {
                        if (!ok) { lblSync.Text = "连不上 GitHub 主站，看底部状态栏"; SetStatus(err); return; }
                        lblSync.Text = "登录码：" + GhDevice.UserCode;
                        using (DeviceLoginForm f = new DeviceLoginForm())
                        {
                            f.ShowDialog(this);
                            if (f.Token.Length > 0)
                            {
                                GhAccount.Token = f.Token;
                                GhAccount.Login = f.Login.Length > 0 ? f.Login : "已登录";
                                inToken.Text = f.Token;
                                SaveCfg();
                                ApplyAccState(null);
                                string nm, e2;
                                string lg = GhAccount.Me(out nm, out e2);
                                if (lg != null) { GhAccount.Login = lg; ApplyAccState(nm); SetStatus("已登录 GitHub：" + lg); }
                                else SetStatus("已登录 GitHub（账号信息读取失败：" + e2 + "）");
                                CheckQuotaAsync();
                            }
                            else if (f.UseManual)
                            {
                                lblSync.Text = "改用手动 Token";
                                SetStatus("去 github.com/settings/tokens 建一个带 gist 权限的 Token，粘到上面的 Token 框再点登录。");
                                try { inToken.Text = ""; inToken.Focus(); } catch { }
                            }
                            else if (f.Error.Length > 0) { lblSync.Text = f.Error; SetStatus(f.Error); }
                            else lblSync.Text = "已取消登录";
                        }
                    });
                });
                return;
            }
            GitHubApi.Token = tk;
            GhAccount.Token = tk;
            lblSync.Text = "校验中…";
            SetStatus("正在校验 Token…");
            ThreadPool.QueueUserWorkItem(delegate
            {
                string nm, err;
                string login = GhAccount.Me(out nm, out err);
                BeginInvoke((Action)delegate
                {
                    if (login == null) { lblSync.Text = err; SetStatus("登录失败：" + err); return; }
                    GhAccount.Login = login;
                    SaveCfg();
                    ApplyAccState(nm);
                    SetStatus("已登录 GitHub：" + login);
                    CheckQuotaAsync();
                });
            });
        }

        void Logout()
        {
            GhAccount.Login = "";
            GhAccount.GistId = "";
            SaveCfg();
            ApplyAccState(null);
            SetStatus("已退出账号（本机记录仍保留，Token 没删）");
        }

        void SyncPushAsync()
        {
            string tk = inToken.Text.Trim();
            if (tk.Length < 10) { SetStatus("先在「设置」页填 GitHub Token。"); SelectTab(4); return; }
            GhAccount.Token = tk;
            lblSync.Text = "上传中…";
            SetStatus("正在把记录上传到 Gist…");
            ThreadPool.QueueUserWorkItem(delegate
            {
                string err;
                string u = GhAccount.Push(out err);
                BeginInvoke((Action)delegate
                {
                    if (u == null) { lblSync.Text = err; SetStatus(err); return; }
                    SaveCfg();
                    lblSync.Text = "上次上传 " + DateTime.Now.ToString("HH:mm") + " 成功";
                    SetStatus("已同步到私有 Gist：" + u);
                });
            });
        }

        void SyncPullAsync()
        {
            string tk = inToken.Text.Trim();
            if (tk.Length < 10) { SetStatus("先在「设置」页填 GitHub Token。"); SelectTab(4); return; }
            GhAccount.Token = tk;
            lblSync.Text = "恢复中…";
            SetStatus("正在从 Gist 恢复记录…");
            ThreadPool.QueueUserWorkItem(delegate
            {
                string err;
                bool ok = GhAccount.Pull(out err);
                BeginInvoke((Action)delegate
                {
                    if (!ok) { lblSync.Text = "连不上 GitHub 主站，看底部状态栏"; SetStatus(err); return; }
                    SaveCfg();
                    RefreshMine();
                    RefreshHist();
                    listSearch.Invalidate();
                    listTrend.Invalidate();
                    lblSync.Text = "已从云端恢复（" + DateTime.Now.ToString("HH:mm") + "）";
                    SetStatus("已从 Gist 恢复收藏与记录");
                });
            });
        }

        void RefreshMine()
        {
            int fav = Store.LoadList(Store.FavPath).Count;
            int inst = Store.LoadList(Store.InstPath).Count;
            int down = Store.Hist("down", 500).Count;
            int view = Store.Hist("view", 500).Count;
            int srch = Store.Hist("search", 500).Count;
            lblStatFav.Text = "★　收藏仓库　　" + fav + " 个";
            lblStatDown.Text = down == 0 ? "⤓　下载完成　　0 次" : ("⤓　下载完成　　" + down + " 次　（涉及 " + inst + " 个仓库）");
            lblStatView.Text = "◉　浏览详情　　" + view + " 次";
            lblStatSearch.Text = "⌕　搜索关键词　" + srch + " 次";
            if (!histPicked)
            {
                histPicked = true;
                if (down == 0 && view == 0 && srch > 0) cboHist.SelectedIndex = 2;
                else if (down == 0 && view > 0) cboHist.SelectedIndex = 1;
            }
            listHist.ApplyTheme();
            RefreshHist();
        }

        string histKind { get { return cboHist.SelectedIndex == 1 ? "view" : (cboHist.SelectedIndex == 2 ? "search" : "down"); } }

        void RefreshHist()
        {
            if (!built) return;
            listHist.BeginUpdate();
            try
            {
                listHist.Items.Clear();
                if (cboHist.SelectedIndex == 3)
                {
                    List<string> favs = Store.LoadList(Store.FavPath);
                    for (int i = 0; i < favs.Count; i++)
                    {
                        ListViewItem li = new ListViewItem("—");
                        li.SubItems.Add(favs[i]);
                        li.SubItems.Add("收藏");
                        listHist.Items.Add(li);
                    }
                    lblHistInfo.Text = "共 " + favs.Count + " 个收藏";
                }
                else
                {
                    List<string[]> hs = Store.Hist(histKind, 300);
                    for (int i = 0; i < hs.Count; i++)
                    {
                        ListViewItem li = new ListViewItem(hs[i][0]);
                        li.SubItems.Add(hs[i][2]);
                        li.SubItems.Add(hs[i][3]);
                        listHist.Items.Add(li);
                    }
                    lblHistInfo.Text = "共 " + hs.Count + " 条 · 双击可重新打开";
                }
            }
            catch { }
            finally { listHist.EndUpdate(); }
        }

        void ClearHistView()
        {
            if (cboHist.SelectedIndex == 3)
            {
                if (MessageBox.Show("确定清空全部收藏？", "极速 GitHub", MessageBoxButtons.OKCancel, MessageBoxIcon.Question) != DialogResult.OK) return;
                Store.SaveList(Store.FavPath, new List<string>());
                listSearch.Invalidate(); listTrend.Invalidate();
                SetStatus("收藏已清空。");
            }
            else
            {
                if (MessageBox.Show("确定清空这类记录？", "极速 GitHub", MessageBoxButtons.OKCancel, MessageBoxIcon.Question) != DialogResult.OK) return;
                string kind = histKind;
                List<string> keep = new List<string>();
                List<string> all = new List<string>();
                try { if (File.Exists(Store.HistPath)) all.AddRange(File.ReadAllLines(Store.HistPath, Encoding.UTF8)); } catch { }
                for (int i = 0; i < all.Count; i++)
                {
                    string[] p = all[i].Split('\t');
                    if (p.Length >= 2 && p[1] == kind) continue;
                    keep.Add(all[i]);
                }
                try { File.WriteAllLines(Store.HistPath, keep.ToArray(), Encoding.UTF8); } catch { }
                SetStatus("记录已清空。");
            }
            RefreshMine();
        }

        void OpenHistItem()
        {
            if (listHist.SelectedItems.Count == 0) return;
            string what = listHist.SelectedItems[0].SubItems[1].Text.Trim();
            if (what.Length == 0) return;
            if (cboHist.SelectedIndex == 0 || cboHist.SelectedIndex == 3)
            {
                string full = what;
                int sp = full.IndexOf(' ');
                if (sp > 0) full = full.Substring(0, sp);
                int slash = full.IndexOf('/');
                if (slash <= 0) return;
                Repo r = new Repo();
                r.Full = full;
                r.Owner = full.Substring(0, slash);
                r.Name = full.Substring(slash + 1);
                r.Url = "https://github.com/" + full;
                GoDownload(r);
            }
            else
            {
                inSearch.Text = what;
                SelectTab(0);
                DoSearch();
            }
        }

        void UpdateQuotaLine()
        {
            int i = cboEngine.SelectedIndex;
            if (i == 4) { lblQuota.Text = "翻译已关闭：列表只显示英文原文。"; return; }
            if (i == 2 && !Baidu.Ready) { lblQuota.Text = "选了「只用百度」，但还没填百度 AppID / 密钥，翻译会用不了。"; return; }
            if (i == 3) { lblQuota.Text = "只用免费引擎（MyMemory），免密钥，长文本会被截到 480 字符。"; return; }
            long left = Trans.LeftChars;
            string lq = left >= 0 ? ("，剩 " + left.ToString("N0") + " 字符" + (left < 60000 ? "（偏低，已自动走百度/免费）" : "")) : "";
            string bd = Baidu.Ready ? "；百度已配置" : "；百度未配置";
            lblQuota.Text = "本月 DeepL 已用额度见下方，目标语言 " + cboTarget.Cur + lq + bd;
        }

        void SelectTab(int idx)
        {
            tabs.Selected = idx;
            for (int i = 0; i < pages.Length; i++) pages[i].Visible = i == idx;
            if (idx == 1 && listTrend.Items.Count == 0) DoTrend();
            if (idx == 3) RefreshMine();
            if (idx == 4) UpdateQuotaLine();
        }

        // ==================== 搜索 / 排行 ====================
        string FilterQuery()
        {
            StringBuilder sb = new StringBuilder();
            if (fLang.Length > 0) sb.Append(" language:").Append(fLang);
            if (fStars.Length > 0) sb.Append(" stars:").Append(fStars);
            if (fPushed.Length > 0) sb.Append(" pushed:>").Append(DateTime.Now.AddDays(-int.Parse(fPushed)).ToString("yyyy-MM-dd"));
            return sb.ToString();
        }

        string FilterText()
        {
            StringBuilder sb = new StringBuilder();
            if (fLang.Length > 0) sb.Append(fLang);
            if (fStars.Length > 0) sb.Append(sb.Length > 0 ? " · " : "").Append("★" + fStars.Replace(">=", "").Replace(">", "") + "+");
            if (fPushed.Length > 0)
            {
                string d = fPushed == "7" ? "近一周" : fPushed == "30" ? "近一月" : fPushed == "90" ? "近三月" : "近一年";
                sb.Append(sb.Length > 0 ? " · " : "").Append(d);
            }
            return sb.ToString();
        }

        void DoSearch()
        {
            string q = inSearch.Text.Trim();
            if (q.Length == 0) { SetStatus("先输入关键词。"); return; }
            currentQuery = q;
            if (chkFav.Checked) { ShowFavorites(q); return; }
            Store.Log("search", q, FilterText().Length > 0 ? ("关键词搜索 · " + FilterText()) : "关键词搜索");

            string full = q + FilterQuery();
            SetStatus("正在搜索 “" + q + "”" + (FilterText().Length > 0 ? "（筛选：" + FilterText() + "）" : "") + "…");
            lblSearchInfo.Text = "搜索中…";
            string sort = cboSort.SelectedIndex == 1 ? "updated" : "stars";

            ThreadPool.QueueUserWorkItem(delegate
            {
                string err;
                List<Repo> list = GitHubApi.Search(full, sort, pageSize, out err);
                BeginInvoke((Action)delegate
                {
                    listSearch.SetItems(list);
                    string ft = FilterText();
                    lblSearchInfo.Text = list.Count == 0
                        ? ("没搜到" + (err != null ? "：" + err : "") + (ft.Length > 0 ? "（当前筛选：" + ft + "）" : ""))
                        : ("找到 " + list.Count + " 个结果" + (ft.Length > 0 ? "　筛选：" + ft : "") + (err != null ? "（" + err + "）" : ""));
                    SetStatus(list.Count > 0 ? "共 " + list.Count + " 个结果，点任意一行看详情" : "没搜到，换个关键词或放宽筛选（英文更容易搜到）");
                    if (list.Count > 0)
                    {
                        ShowDetail(detailSearch, list[0]);
                        TranslateAsync(list, listSearch, detailSearch);
                    }
                });
            });
        }

        // 结果先上屏，再逐条翻译描述（每 3 条刷新一次界面）
        void TranslateAsync(List<Repo> list, RepoList target, DetailPanel dp)
        {
            if (!Trans.Ready || !Trans.AutoDesc) return;
            int cap = transScope == 0 ? 0 : (transScope == 1 ? 6 : 15);
            if (cap == 0) return;
            ThreadPool.QueueUserWorkItem(delegate
            {
                int done = 0;
                for (int i = 0; i < list.Count && done < cap; i++)
                {
                    if (list[i].Desc.Length < 4 || list[i].DescZh.Length > 0) continue;
                    string e2, by;
                    string zh = Trans.Do(list[i].Desc, out e2, out by);
                    if (zh != null && by != null && by.Length > 0) { list[i].DescZh = zh; list[i].Translated = true; }
                    done++;
                    if (done % 3 == 0)
                    {
                        Repo cur = list[i];
                        BeginInvoke((Action)delegate
                        {
                            target.Invalidate();
                            if (dp.Cur != null && dp.Cur.Full == cur.Full) dp.ShowRepo(cur);
                        });
                    }
                }
                BeginInvoke((Action)delegate
                {
                    target.Invalidate();
                    if (dp.Cur != null) dp.ShowRepo(dp.Cur);
                });
            });
        }

        void ShowFavorites(string keyword)
        {
            List<string> favs = Store.LoadList(Store.FavPath);
            List<Repo> list = new List<Repo>();
            for (int i = 0; i < favs.Count; i++)
            {
                string f = favs[i];
                int slash = f.IndexOf('/');
                if (slash <= 0) continue;
                if (keyword.Length > 0 && f.IndexOf(keyword, StringComparison.OrdinalIgnoreCase) < 0) continue;
                Repo r = new Repo();
                r.Full = f;
                r.Owner = f.Substring(0, slash);
                r.Name = f.Substring(slash + 1);
                r.Url = "https://github.com/" + f;
                r.Desc = "（收藏项，选中后会加载真实信息）";
                list.Add(r);
            }
            listSearch.SetItems(list);
            lblSearchInfo.Text = "收藏夹 " + list.Count + " 个";
            SetStatus(list.Count == 0 ? "收藏夹是空的" : "点一行即自动加载详情");
        }

        void TranslateDescs(List<Repo> list, ref string err)
        {
            if (!Trans.Ready || !Trans.AutoDesc) return;
            int budget = 0;
            for (int i = 0; i < list.Count && budget < 24; i++)
            {
                if (list[i].Desc.Length < 4) continue;
                string e2, by;
                string zh = Trans.Do(list[i].Desc, out e2, out by);
                if (zh != null && by != null && by.Length > 0)
                {
                    list[i].DescZh = zh;
                    list[i].Translated = true;
                }
                budget++;
            }
        }

        void DoTrend()
        {
            string lang = cboLang.SelectedIndex <= 0 ? "" : cboLang.Cur;
            string since = cboSince.SelectedIndex == 0 ? "daily" : (cboSince.SelectedIndex == 2 ? "monthly" : "weekly");
            lblTrendInfo.Text = "正在拉取热门榜…";
            SetStatus("正在拉取" + cboSince.Cur + "热门…");

            ThreadPool.QueueUserWorkItem(delegate
            {
                string err;
                List<Repo> list = GitHubApi.Trending(lang, since, out err);
                BeginInvoke((Action)delegate
                {
                    listTrend.SetItems(list);
                    lblTrendInfo.Text = list.Count == 0
                        ? ("榜单读取失败" + (err != null ? "：" + err : ""))
                        : ((lang.Length == 0 ? "全部语言" : lang) + " · " + cboSince.Cur + "热门 " + list.Count + " 个");
                    SetStatus(list.Count > 0 ? "点一行看详情，或点“下载”取最新版" : "榜单没拉到，稍后再试");
                    if (list.Count > 0)
                    {
                        ShowDetail(detailTrend, list[0]);
                        TranslateAsync(list, listTrend, detailTrend);
                    }
                });
            });
        }

        void ShowDetail(DetailPanel d, Repo r)
        {
            d.ShowRepo(r);
            if (r == null) return;
            if (r.Stars == 0 && r.Desc.Length == 0 && r.DescZh.Length == 0)
            {
                string full = r.Full;
                RepoList target = (d == detailTrend) ? listTrend : listSearch;
                ThreadPool.QueueUserWorkItem(delegate
                {
                    string err;
                    Repo real = GitHubApi.Get(r.Owner, r.Name, out err);
                    if (real == null) return;
                    if (Trans.Ready && Trans.AutoDesc && real.Desc.Length > 3)
                    {
                        string e2, by;
                        string zh = Trans.Do(real.Desc, out e2, out by);
                        if (zh != null && by != null && by.Length > 0) { real.DescZh = zh; real.Translated = true; }
                    }
                    BeginInvoke((Action)delegate
                    {
                        if (d.Cur != null && d.Cur.Full == full) d.ShowRepo(real);
                        for (int i = 0; i < target.Items.Count; i++)
                            if (target.Items[i].Full == full) target.Items[i] = real;
                        target.Invalidate();
                    });
                });
            }
        }

        void LoadReadme(DetailPanel d)
        {
            Repo r = d.Cur;
            if (r == null) return;
            d.ReadmeTitle.Text = "简介（读取中…）";
            d.Readme.Text = "";
            d.Readme.ForeColor = T.Dim2;
            string full = r.Full;
            string owner = r.Owner, name = r.Name;

            ThreadPool.QueueUserWorkItem(delegate
            {
                string err;
                string md = GitHubApi.Readme(owner, name, 700, out err);
                string zh = null;
                if (md.Length > 0 && Trans.Ready)
                {
                    string e2, by;
                    zh = Trans.Do(md, out e2, out by);
                }
                BeginInvoke((Action)delegate
                {
                    if (d.Cur == null || d.Cur.Full != full) return;
                    if (md.Length == 0)
                    {
                        d.ReadmeTitle.Text = "简介（读取失败）";
                        d.Readme.Text = err == null ? "这个仓库没有 README" : err;
                        d.Readme.ForeColor = T.Bad;
                        return;
                    }
                    d.ReadmeTitle.Text = zh != null ? "简介（DeepL 中译）" : "简介（原文）";
                    d.Readme.Text = zh != null ? zh : md;
                    d.Readme.ForeColor = T.Text;
                });
            });
        }

        void GoDownload(Repo r)
        {
            inUrl.Text = "https://github.com/" + r.Full + "/releases";
            SelectTab(2);
            SetStatus("已带入 " + r.Full + "，正在解析版本…");
            ParseAsync();
        }

        void OpenUrl(string url)
        {
            try { Process.Start(url); } catch (Exception ex) { SetStatus("打不开浏览器：" + ex.Message); }
        }

        // ==================== 配置 ====================
        string lastDir = "";
        string defaultDir = "";

        void LoadCfg()
        {
            string mirrors = Mirrors.Default;
            try { if (File.Exists(MirrorsPath)) mirrors = File.ReadAllText(MirrorsPath, Encoding.UTF8); } catch { }

            inSave.Text = SuggestDir();
            try
            {
                if (File.Exists(CfgPath))
                {
                    foreach (string raw in File.ReadAllLines(CfgPath, Encoding.UTF8))
                    {
                        int eq = raw.IndexOf('=');
                        if (eq <= 0) continue;
                        string k = raw.Substring(0, eq).Trim();
                        string v = raw.Substring(eq + 1).Trim();
                        if (k == "saveDir" && v.Length > 0) lastDir = v;
                        else if (k == "defaultDir" && v.Length > 0) defaultDir = v;
                        else if (k == "threads") { int n; if (int.TryParse(v, out n) && n >= 1 && n <= 64) numThreads.Value = n; }
                        else if (k == "deeplKey" && v.Length > 0) Trans.Key = v;
                        else if (k == "engine") Trans.Engine = v;
                        else if (k == "targetLang") Trans.TargetLang = v;
                        else if (k == "autoTrans") Trans.AutoDesc = v == "1";
                        else if (k == "ghToken") GitHubApi.Token = v;
                        else if (k == "ghClient" && v.Length > 5) GhDevice.Client = v;
                        else if (k == "pageSize") { int n; if (int.TryParse(v, out n) && n >= 10 && n <= 50) pageSize = n; }
                        else if (k == "theme")
                        {
                            themeMode = v.Length == 0 ? "dark" : v;
                            if (v == "auto") T.SetTheme(!Look.SystemLight());
                            else T.SetTheme(v != "light");
                        }
                        else if (k == "accent") { Look.Accent = v; Look.ApplyAccent(); }
                        else if (k == "font") { int fn; if (int.TryParse(v, out fn) && fn >= 0 && fn <= 2) cboFont.SelectedIndex = fn; }
                        else if (k == "baiduId") Trans.BaiduId = v;
                        else if (k == "baiduKey") Trans.BaiduKey = v;
                        else if (k == "lowQuota") Trans.LowQuotaSwitch = v == "1";
                        else if (k == "ghLogin") GhAccount.Login = v;
                        else if (k == "gistId") GhAccount.GistId = v;
                        else if (k == "scope") { int n; if (int.TryParse(v, out n) && n >= 0 && n <= 2) transScope = n; }
                        else if (k == "proxy") NetSetup.ProxyUrl = v;
                        else if (k == "limit") { int n; if (int.TryParse(v, out n) && n >= 0 && n < cboLimit.Items.Count) cboLimit.SelectedIndex = n; }
                        else if (k == "after") { int n; if (int.TryParse(v, out n) && n >= 0 && n < cboAfter.Items.Count) cboAfter.SelectedIndex = n; }
                        else if (k == "clip") chkClip.Checked = v == "1";
                        else if (k == "tray") chkTray.Checked = v == "1";
                        else if (k == "fLang") fLang = v;
                        else if (k == "fStars") fStars = v;
                        else if (k == "fPushed") fPushed = v;
                    }
                }
            }
            catch { }

            if (defaultDir.Length > 0) inSave.Text = defaultDir;
            else if (lastDir.Length > 0) inSave.Text = lastDir;

            inKey.Text = Trans.Key;
            inToken.Text = GitHubApi.Token;
            GhAccount.Token = GitHubApi.Token;
            inBaiduId.Text = Trans.BaiduId;
            inBaiduKey.Text = Trans.BaiduKey;
            chkLowQuota.Checked = Trans.LowQuotaSwitch;
            cboScope.SelectedIndex = transScope;
            cboEngine.SelectedIndex = Trans.Engine == "off" ? 4
                : (Trans.Engine == "baidu" ? 2 : (Trans.Engine == "free" ? 3 : (Trans.Engine == "deepl" ? 1 : 0)));
            cboTarget.SelectedIndex = Trans.TargetLang == "ZH-HANT" ? 1 : (Trans.TargetLang == "EN" ? 2 : 0);
            chkAuto.Checked = Trans.AutoDesc;
            themeBusy = true;
            cboTheme.SelectedIndex = themeMode == "auto" ? 2 : (T.Dark ? 0 : 1);
            cboAccent.SelectedIndex = Look.Accent == "blue" ? 1 : (Look.Accent == "purple" ? 2 : 0);
            themeBusy = false;
            inProxy.Text = NetSetup.ProxyUrl;

            ApplyTheme();
            BuildChannelRows(mirrors);
            UpdateSpace();
            ApplyAccState(null);
            UpdateQuotaLine();
            SetStatus("就绪：搜 GitHub 仓库，或去“下载”页粘地址。");
            lblRight.Text = Trans.Ready ? "翻译：" + EngineName() : "翻译：未启用";
            CheckQuotaAsync();
        }

        string EngineName()
        {
            string e = Trans.Engine;
            if (e == "deepl") return "DeepL";
            if (e == "baidu") return "百度";
            if (e == "free") return "免费引擎";
            if (e == "off") return "关闭";
            return Baidu.Ready ? "自动（DeepL/百度）" : "自动（DeepL/免费）";
        }

        string SuggestDir()
        {
            string sysDown = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), "Downloads");
            try
            {
                DriveInfo best = null;
                foreach (DriveInfo d in DriveInfo.GetDrives())
                {
                    if (!d.IsReady || d.DriveType != DriveType.Fixed) continue;
                    if (d.Name.StartsWith("C", StringComparison.OrdinalIgnoreCase)) continue;
                    if (best == null || d.AvailableFreeSpace > best.AvailableFreeSpace) best = d;
                }
                if (best != null && best.AvailableFreeSpace > 5L * 1024 * 1024 * 1024)
                    return Path.Combine(best.Name, "Downloads");
            }
            catch { }
            return sysDown;
        }

        void SaveCfg()
        {
            try
            {
                StringBuilder sb = new StringBuilder();
                sb.AppendLine("saveDir=" + inSave.Text);
                sb.AppendLine("defaultDir=" + defaultDir);
                sb.AppendLine("threads=" + ((int)numThreads.Value));
                sb.AppendLine("deeplKey=" + Trans.Key);
                sb.AppendLine("engine=" + Trans.Engine);
                sb.AppendLine("targetLang=" + Trans.TargetLang);
                sb.AppendLine("autoTrans=" + (Trans.AutoDesc ? "1" : "0"));
                sb.AppendLine("ghToken=" + GitHubApi.Token);
                sb.AppendLine("pageSize=" + pageSize);
                sb.AppendLine("theme=" + themeMode);
                sb.AppendLine("accent=" + Look.Accent);
                sb.AppendLine("font=" + cboFont.SelectedIndex);
                sb.AppendLine("baiduId=" + Trans.BaiduId);
                sb.AppendLine("baiduKey=" + Trans.BaiduKey);
                sb.AppendLine("lowQuota=" + (Trans.LowQuotaSwitch ? "1" : "0"));
                sb.AppendLine("ghLogin=" + GhAccount.Login);
                sb.AppendLine("gistId=" + GhAccount.GistId);
                sb.AppendLine("scope=" + transScope);
                sb.AppendLine("proxy=" + NetSetup.ProxyUrl);
                sb.AppendLine("limit=" + cboLimit.SelectedIndex);
                sb.AppendLine("after=" + cboAfter.SelectedIndex);
                sb.AppendLine("clip=" + (chkClip.Checked ? "1" : "0"));
                sb.AppendLine("tray=" + (chkTray.Checked ? "1" : "0"));
                sb.AppendLine("fLang=" + fLang);
                sb.AppendLine("fStars=" + fStars);
                sb.AppendLine("fPushed=" + fPushed);
                File.WriteAllText(CfgPath, sb.ToString(), Encoding.UTF8);
            }
            catch { }
            try { File.WriteAllText(MirrorsPath, CurrentMirrorsText(), Encoding.UTF8); } catch { }
        }

        void SaveSettings()
        {
            Trans.Key = inKey.Text.Trim();
            Trans.BaiduId = inBaiduId.Text.Trim();
            Trans.BaiduKey = inBaiduKey.Text.Trim();
            int ei = cboEngine.SelectedIndex;
            Trans.Engine = ei == 4 ? "off" : (ei == 3 ? "free" : (ei == 2 ? "baidu" : (ei == 1 ? "deepl" : "auto")));
            Trans.TargetLang = cboTarget.SelectedIndex == 1 ? "ZH-HANT" : (cboTarget.SelectedIndex == 2 ? "EN" : "ZH");
            Trans.AutoDesc = chkAuto.Checked;
            Trans.LowQuotaSwitch = chkLowQuota.Checked;
            transScope = cboScope.SelectedIndex < 0 ? 1 : cboScope.SelectedIndex;
            NetSetup.ProxyUrl = inProxy.Text.Trim();
            GitHubApi.Token = inToken.Text.Trim();
            GhAccount.Token = GitHubApi.Token;
            if (GhAccount.Login.Length > 0 && GitHubApi.Token.Length < 10) GhAccount.Login = "";
            SaveCfg();
            ApplyAccState(null);
            UpdateQuotaLine();
            lblRight.Text = Trans.Ready ? "翻译：" + EngineName() : "翻译：未启用";
            SetStatus("设置已保存。");
            CheckQuotaAsync();
        }

        void ShowFilter()
        {
            using (FilterForm f = new FilterForm(fLang, fStars, fPushed))
            {
                if (f.ShowDialog(this) != DialogResult.OK) return;
                fLang = f.Lang;
                fStars = f.Stars;
                fPushed = f.Pushed;
                SaveCfg();
                string ft = FilterText();
                SetStatus(ft.Length > 0 ? ("已应用筛选：" + ft) : "已清除筛选。");
                if (currentQuery.Length > 0) DoSearch();
                else lblSearchInfo.Text = ft.Length > 0 ? ("筛选：" + ft + "，输入关键词搜索") : "输入关键词，回车或点“搜索”";
            }
        }

        void ProxyTestAsync()
        {
            string px = inProxy.Text.Trim();
            NetSetup.ProxyUrl = px;
            SetStatus("正在测试代理" + (px.Length == 0 ? "（跟随系统）" : "：" + px) + "…");
            ThreadPool.QueueUserWorkItem(delegate
            {
                Stopwatch sw = Stopwatch.StartNew();
                string msg;
                try
                {
                    HttpWebRequest req = (HttpWebRequest)WebRequest.Create("https://api.github.com/rate_limit");
                    req.UserAgent = "FastGitHub/4.2";
                    req.Timeout = 15000;
                    req.KeepAlive = false;
                    req.Proxy = NetSetup.Make(px);
                    using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                        msg = "代理可用：api.github.com " + (int)resp.StatusCode + "，" + sw.ElapsedMilliseconds + " ms";
                }
                catch (Exception ex) { msg = "代理不通：" + Hx.StatusOf(ex); }
                try { BeginInvoke((Action)delegate { SetStatus(msg); }); } catch { }
            });
        }

        void ClearCache()
        {
            try { if (File.Exists(Trans.CachePath)) File.Delete(Trans.CachePath); } catch { }
            SetStatus("翻译缓存已清空。");
        }

        void CheckQuotaAsync()
        {
            if (!Trans.Ready) { lblQuota.Text = "翻译未启用，或没有填密钥。"; return; }
            ThreadPool.QueueUserWorkItem(delegate
            {
                string err;
                string u = Trans.Usage(out err);
                BeginInvoke((Action)delegate
                {
                    if (u != null)
                    {
                        lblQuota.Text = "本月额度：" + u + "；本地已缓存 " + Trans.CacheCount() + " 条译文";
                        lblRight.Text = "DeepL：" + u;
                        lblTopQuota.Text = Trans.LeftChars >= 0 ? ("DeepL 剩 " + (Trans.LeftChars / 1000) + "k") : "DeepL 额度未知";
                    }
                    else
                    {
                        lblQuota.Text = "额度查询失败：" + (err == null ? "未知原因" : err);
                        lblRight.Text = "翻译：DeepL（额度未知）";
                        lblTopQuota.Text = "DeepL 额度未知";
                    }
                });
            });
        }

        string CurrentMirrorsText()
        {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lvChannels.Items.Count; i++) sb.AppendLine((string)lvChannels.Items[i].Tag);
            return sb.ToString();
        }

        void SetDefaultDir()
        {
            string d = inSave.Text.Trim();
            if (d.Length == 0) { SetStatus("先填一个目录。"); return; }
            try
            {
                if (!Directory.Exists(d)) Directory.CreateDirectory(d);
                defaultDir = d;
                SaveCfg();
                SetStatus("已把 “" + d + "” 设为默认保存位置。");
            }
            catch (Exception ex) { SetStatus("这个目录用不了：" + ex.Message); }
        }

        void ChooseFolder()
        {
            using (FolderBrowserDialog f = new FolderBrowserDialog())
            {
                f.Description = "选择保存目录";
                if (Directory.Exists(inSave.Text)) f.SelectedPath = inSave.Text;
                if (f.ShowDialog(this) == DialogResult.OK) inSave.Text = f.SelectedPath;
            }
        }

        void UpdateSpace()
        {
            try
            {
                string root = Path.GetPathRoot(inSave.Text.Trim());
                if (string.IsNullOrEmpty(root)) { lblSpace.Text = ""; return; }
                DriveInfo di = new DriveInfo(root);
                lblSpace.Text = "该盘剩余 " + Fmt(di.AvailableFreeSpace);
                lblSpace.ForeColor = di.AvailableFreeSpace < 1024L * 1024 * 1024 ? T.Bad : T.Dim2;
            }
            catch { lblSpace.Text = ""; }
        }

        void SetStatus(string v) { lblStatus.Text = v; }

        static string ChannelName(string prefix)
        {
            if (prefix.Equals("DIRECT", StringComparison.OrdinalIgnoreCase)) return "GitHub 直连";
            return prefix.Replace("https://", "").Replace("http://", "").TrimEnd('/');
        }

        static string ChannelNote(string prefix)
        {
            if (prefix.Equals("DIRECT", StringComparison.OrdinalIgnoreCase)) return "不加中转，能通就最快";
            string h = prefix.ToLowerInvariant();
            if (h.Contains("hk.gh-proxy")) return "香港节点，国内通常最快";
            if (h.Contains("gh-proxy.com")) return "公共中转，稳定但有时慢";
            if (h.Contains("ghfast")) return "公共中转，常被墙";
            if (h.Contains("ghproxy.net")) return "公共中转，偶尔超时";
            if (h.Contains("ghproxy.cc")) return "公共中转";
            if (h.Contains("ghps.cc")) return "公共中转";
            if (h.Contains("llkk")) return "公共中转";
            if (h.Contains("gitproxy")) return "公共中转，可能需要授权";
            if (h.Contains("moeyy")) return "公共中转";
            return "自定义通道";
        }

        void BuildChannelRows(string mirrorsText)
        {
            List<string> raw = Mirrors.Parse(mirrorsText);
            if (raw.Count == 0) raw = Mirrors.Parse(Mirrors.Default);
            lvChannels.Items.Clear();
            for (int i = 0; i < raw.Count; i++)
            {
                ListViewItem it = new ListViewItem(ChannelName(raw[i]));
                it.SubItems.Add("-待测");
                it.SubItems.Add("-");
                it.SubItems.Add(ChannelNote(raw[i]));
                it.Tag = raw[i];
                lvChannels.Items.Add(it);
            }
        }

        void ResetMirrors()
        {
            BuildChannelRows(Mirrors.Default);
            SaveCfg();
            probed.Clear();
            SetStatus("已恢复默认通道列表。");
        }

        // ==================== 下载 ====================
        string CurrentTargetUrl()
        {
            GhApi.Asset a = SelectedAsset();
            if (a != null) return a.Url;
            return inUrl.Text.Trim();
        }

        GhApi.Asset SelectedAsset()
        {
            if (lvFiles.SelectedItems.Count == 0) return null;
            return lvFiles.SelectedItems[0].Tag as GhApi.Asset;
        }

        void ParseAsync()
        {
            if (parsing) return;
            string url = inUrl.Text.Trim();
            if (url.Length == 0) { SetStatus("先把地址填上。"); return; }

            if (GhApi.IsDirectFile(url))
            {
                releases.Clear();
                cboVer.Items.Clear();
                lvFiles.Items.Clear();
                GhApi.Asset a = new GhApi.Asset();
                a.Url = url;
                try
                {
                    string p = new Uri(url).AbsolutePath;
                    a.Name = Uri.UnescapeDataString(p.Substring(p.LastIndexOf('/') + 1));
                }
                catch { a.Name = "直接下载"; }
                AddFileRow(a, "直链", "—");
                if (lvFiles.Items.Count > 0) lvFiles.Items[0].Selected = true;
                SetStatus("这是文件直链，点“开始下载”即可。");
                return;
            }

            string owner, repo, tag;
            if (!GhApi.TryParseRepo(url, out owner, out repo, out tag))
            {
                SetStatus("没认出这是 GitHub 地址。也可以直接粘文件直链（含 /releases/download/）。");
                return;
            }

            parsing = true;
            btnParse.Enabled = false;
            SetStatus("正在读取 " + owner + "/" + repo + " 的版本列表…");

            ThreadPool.QueueUserWorkItem(delegate
            {
                string err = null;
                List<GhApi.Release> list = null;
                try { list = Gh.GetReleases(owner, repo, "", out err); }
                catch (Exception ex) { err = ex.Message; }

                BeginInvoke((Action)delegate
                {
                    parsing = false;
                    btnParse.Enabled = true;
                    if (list == null || list.Count == 0)
                    {
                        SetStatus("读取失败：" + (err == null ? "没有找到可下载的发布版本" : err));
                        return;
                    }
                    releases = list;
                    cboVer.Items.Clear();
                    for (int i = 0; i < releases.Count; i++)
                    {
                        GhApi.Release r = releases[i];
                        string str = r.Tag;
                        if (r.Prerelease) str += "   · 预发布";
                        else if (i == 0) str += "   · 最新";
                        if (r.Published.Length >= 10) str += "   · " + r.Published.Substring(0, 10);
                        str += "   · " + r.Assets.Count + " 个文件";
                        cboVer.Items.Add(str);
                    }
                    if (cboVer.Items.Count > 0) cboVer.SelectedIndex = 0;
                    SetStatus("读到 " + releases.Count + " 个版本。");
                });
            });
        }

        void FillFiles()
        {
            lvFiles.Items.Clear();
            if (releases.Count == 0) return;
            int idx = cboVer.SelectedIndex;
            if (idx < 0 || idx >= releases.Count) idx = 0;
            List<GhApi.Asset> list = releases[idx].Assets;
            string filter = cboFilter.SelectedIndex <= 0 ? "本机" : cboFilter.Cur;
            bool any = false;

            for (int i = 0; i < list.Count; i++)
            {
                GhApi.Asset a = list[i];
                string plat = Gh.PlatformOf(a.Name);
                string arch = Gh.ArchOf(a.Name);
                if (filter == "只看 Windows" && plat != "Windows") continue;
                if (filter == "只看 macOS" && plat != "macOS") continue;
                if (filter == "只看 Linux" && plat != "Linux") continue;
                if (filter == "本机" && plat != "Windows") continue;
                AddFileRow(a, plat, arch);
                any = true;
            }
            if (!any && filter == "本机")
            {
                for (int i = 0; i < list.Count; i++) AddFileRow(list[i], Gh.PlatformOf(list[i].Name), Gh.ArchOf(list[i].Name));
                cboFilter.SelectedIndex = 1;
                SetStatus("这个版本没有 Windows 能直接用的文件，已显示全部平台。");
            }
            int best = PickBestRow();
            if (best >= 0 && best < lvFiles.Items.Count)
            {
                lvFiles.Items[best].Selected = true;
                lvFiles.Items[best].Focused = true;
                lvFiles.EnsureVisible(best);
            }
        }

        void AddFileRow(GhApi.Asset a, string plat, string arch)
        {
            ListViewItem it = new ListViewItem(a.Name);
            it.SubItems.Add(plat);
            it.SubItems.Add(arch);
            it.SubItems.Add(a.Size > 0 ? Fmt(a.Size) : "-未知");
            int idx = cboVer.SelectedIndex;
            string date = "—";
            if (idx >= 0 && idx < releases.Count && releases[idx].Published.Length >= 10)
                date = releases[idx].Published.Substring(0, 10);
            it.SubItems.Add(date);
            string n = a.Name.ToLowerInvariant(), note = "";
            if (n.EndsWith(".exe")) note = n.Contains("setup") ? "安装版" : "免安装版";
            else if (n.EndsWith(".msi")) note = "安装包";
            else if (n.EndsWith(".dmg")) note = "mac 磁盘映像";
            else if (n.EndsWith(".zip")) note = "压缩包";
            else if (n.EndsWith(".tar.gz")) note = "压缩包";
            it.SubItems.Add(note);
            it.Tag = a;
            lvFiles.Items.Add(it);
        }

        int PickBestRow()
        {
            int anyExe = -1, anySetup = -1, anyWin = -1, anX64 = -1;
            for (int i = 0; i < lvFiles.Items.Count; i++)
            {
                GhApi.Asset a = lvFiles.Items[i].Tag as GhApi.Asset;
                if (a == null) continue;
                string n = a.Name.ToLowerInvariant();
                if (n.EndsWith(".exe") && !n.Contains("setup") && !n.Contains("installer")) return i;
                if (n.EndsWith(".exe") && anyExe < 0) anyExe = i;
                if (anySetup < 0 && (n.EndsWith(".msi") || n.Contains("setup"))) anySetup = i;
                if (anyWin < 0 && Gh.PlatformOf(a.Name) == "Windows") anyWin = i;
                if (anX64 < 0 && Gh.ArchOf(a.Name) == "x64") anX64 = i;
            }
            if (anyExe >= 0) return anyExe;
            if (anySetup >= 0) return anySetup;
            if (anyWin >= 0) return anyWin;
            if (anX64 >= 0) return anX64;
            return lvFiles.Items.Count > 0 ? 0 : -1;
        }

        void OneClickLatest()
        {
            if (inUrl.Text.Trim().Length == 0) { SetStatus("先填地址，或从搜索结果里点“下载”。"); return; }
            if (releases.Count == 0) { SetStatus("还没有版本信息，先解析一下。"); ParseAsync(); return; }
            int best = PickBestRow();
            if (best < 0) { SetStatus("这个版本没有可下载的文件。"); return; }
            lvFiles.Items[best].Selected = true;
            StartDownload();
        }

        void ProbeAsync()
        {
            string url = CurrentTargetUrl();
            if (url.Length == 0) { SetStatus("先解析出要下载的文件。"); return; }

            List<string> raws = new List<string>();
            for (int i = 0; i < lvChannels.Items.Count; i++) raws.Add((string)lvChannels.Items[i].Tag);
            if (raws.Count == 0)
            {
                BuildChannelRows(Mirrors.Default);
                for (int i = 0; i < lvChannels.Items.Count; i++) raws.Add((string)lvChannels.Items[i].Tag);
            }

            for (int i = 0; i < lvChannels.Items.Count; i++)
            {
                lvChannels.Items[i].SubItems[1].Text = "~测速中";
                lvChannels.Items[i].SubItems[2].Text = "-";
            }
            btnProbe.Enabled = false;
            btnStart.Enabled = false;
            SetStatus("正在 " + raws.Count + " 个通道上采样测速，约 3 秒…");

            ThreadPool.QueueUserWorkItem(delegate
            {
                object lk = new object();
                int pending = raws.Count;
                ManualResetEvent fin = new ManualResetEvent(false);
                double[] spd = new double[raws.Count];
                string[] errs = new string[raws.Count];
                long total = -1;

                for (int i = 0; i < raws.Count; i++)
                {
                    int idx = i;
                    ThreadPool.QueueUserWorkItem(delegate
                    {
                        long ts; string e;
                        double v = Probe.Measure(Mirrors.Combine(raws[idx], url), "", out ts, out e, 3000);
                        spd[idx] = v; errs[idx] = e;
                        if (ts > 0) { lock (lk) { total = ts; } }
                        if (Interlocked.Decrement(ref pending) == 0) fin.Set();
                    });
                }
                fin.WaitOne(20000);

                List<int> order = new List<int>();
                for (int i = 0; i < raws.Count; i++) order.Add(i);
                order.Sort(delegate (int a, int b) { return spd[b].CompareTo(spd[a]); });

                BeginInvoke((Action)delegate
                {
                    probed.Clear();
                    lvChannels.Items.Clear();
                    for (int k = 0; k < order.Count; k++)
                    {
                        int i = order[k];
                        ListViewItem it = new ListViewItem(ChannelName(raws[i]));
                        it.SubItems.Add(spd[i] > 0 ? "@可用" : "!失败");
                        it.SubItems.Add(spd[i] > 0 ? Fmt((long)spd[i]) + "/s" : "-");
                        string note = ChannelNote(raws[i]);
                        if (spd[i] <= 0 && errs[i] != null)
                        {
                            string e = errs[i];
                            if (e.Length > 34) e = e.Substring(0, 34) + "…";
                            note = e;
                        }
                        it.SubItems.Add(note);
                        it.Tag = raws[i];
                        lvChannels.Items.Add(it);
                        if (spd[i] > 0) probed.Add(new KeyValuePair<string, double>(raws[i], spd[i]));
                    }
                    btnProbe.Enabled = true;
                    btnStart.Enabled = true;
                    if (diagMode && lvChannels.Items.Count > 0)
                    {
                        diagMode = false;
                        ListViewItem first = lvChannels.Items[0];
                        if (probed.Count > 0)
                            first.SubItems[3].Text = "★ 推荐走这条　" + first.SubItems[3].Text;
                    }
                    string best = probed.Count > 0
                        ? ChannelName(probed[0].Key) + "（" + Fmt((long)probed[0].Value) + "/s）"
                        : "没有可用通道";
                    // 线程数自适应：弱网开太多线程反而更慢
                    if (probed.Count > 0)
                    {
                        double top = probed[0].Value;
                        int want = top < 300 * 1024 ? 8 : (top < 1024 * 1024 ? 12 : (top < 4 * 1024 * 1024 ? 16 : 24));
                        if (numThreads.Value != want)
                        {
                            numThreads.Value = want;
                            best += "，并发自适应调到 " + want;
                        }
                    }
                    SetStatus("测速完成" + (total > 0 ? "，文件 " + Fmt(total) : "") + "；最快：" + best);
                });
            });
        }

        void StartDownload() { StartDownload(false); }

        void StartDownload(bool fromQueue)
        {
            // 正在下载时再点“开始下载”：直接入队，不打断当前任务
            if (!fromQueue && dlThread != null && dlThread.IsAlive)
            {
                string qu = CurrentTargetUrl();
                if (qu.Length == 0) { SetStatus("先解析出要下载的文件。"); return; }
                GhApi.Asset qa = SelectedAsset();
                foreach (QJob q0 in queue) if (q0.Url == qu) { SetStatus("这个已经在队列里了。"); return; }
                queue.Add(new QJob { Url = qu, Name = qa != null ? qa.Name : "" });
                SetStatus("已加入队列（排队 " + queue.Count + " 个），当前下载完成后自动开始。");
                return;
            }

            string url = forceUrl != null ? forceUrl : CurrentTargetUrl();
            bool queued = forceUrl != null;
            forceUrl = null;
            if (url.Length == 0) { SetStatus("先解析出要下载的文件。"); return; }

            string dir = inSave.Text.Trim();
            if (dir.Length == 0) dir = SuggestDir();

            GhApi.Asset a = queued ? null : SelectedAsset();
            string name = a != null && a.Name.Length > 0 ? a.Name : (forceName != null && forceName.Length > 0 ? forceName : null);
            forceName = null;
            if (string.IsNullOrEmpty(name))
            {
                try
                {
                    string p = new Uri(url).AbsolutePath;
                    name = Uri.UnescapeDataString(p.Substring(p.LastIndexOf('/') + 1));
                }
                catch { name = "download.bin"; }
            }
            if (name.IndexOf('.') < 0) name = name + ".bin";

            try { if (!Directory.Exists(dir)) Directory.CreateDirectory(dir); }
            catch (Exception ex) { SetStatus("保存目录不可用：" + ex.Message); return; }

            string save = Path.Combine(dir, name);
            // 已有同名文件：有 .part 就续传；完整文件则自动改名，不再弹窗、不再覆盖
            if (File.Exists(save) && !File.Exists(save + ".part")) save = UniquePath(save);
            savedPath = save;
            lastDigest = a != null ? (a.Digest ?? "") : "";

            try
            {
                DriveInfo di = new DriveInfo(Path.GetPathRoot(save));
                if (a != null && a.Size > 0 && di.AvailableFreeSpace < a.Size + 500L * 1024 * 1024)
                {
                    SetStatus("空间不够：该盘只剩 " + Fmt(di.AvailableFreeSpace) + "，文件需要 " + Fmt(a.Size) + "。");
                    return;
                }
            }
            catch { }

            List<string> srcs = new List<string>();
            if (probed.Count > 0)
            {
                for (int i = 0; i < probed.Count; i++)
                    srcs.Add(Mirrors.Combine(probed[(i + chRot) % probed.Count].Key, url));
            }
            if (srcs.Count == 0)
            {
                List<string> direct = new List<string>();
                int cn = lvChannels.Items.Count;
                for (int k = 0; k < cn; k++)
                {
                    int i = (k + chRot) % cn;
                    string tag = (string)lvChannels.Items[i].Tag;
                    if (tag.Trim().Equals("DIRECT", StringComparison.OrdinalIgnoreCase)) direct.Add(Mirrors.Combine(tag, url));
                    else srcs.Add(Mirrors.Combine(tag, url));
                }
                srcs.AddRange(direct);
            }
            if (srcs.Count == 0) srcs.Add(url);

            dl = new Downloader();
            dl.SavePath = save;
            dl.Sources = srcs;
            dl.Concurrency = (int)numThreads.Value;
            dl.MaxBps = LimitBps();
            dl.ProxyUrl = NetSetup.ProxyUrl;
            lastBytes = 0;
            lastTick = DateTime.Now;
            tickCount = 0;
            spark.Clear();
            prog.Value = 0;

            btnStart.Enabled = false;
            btnProbe.Enabled = false;
            btnPause.Enabled = true;
            btnPause.Text = "暂停";
            btnCancel.Enabled = true;
            btnOpen.Enabled = false;
            SetStatus("正在初始化…");

            dlThread = new Thread(delegate ()
            {
                try
                {
                    dl.Init();
                    if (dl.Finished)
                    {
                        BeginInvoke((Action)delegate
                        {
                            prog.Value = prog.Maximum;
                            lblBig.Text = "完成  " + Fmt(dl.Size);
                            SetStatus("文件已存在且大小一致，无需重复下载。");
                            ResetButtons(true);
                        });
                        return;
                    }
                    BeginInvoke((Action)delegate
                    {
                        prog.Maximum = 1000;
                        SetStatus((dl.Size > 0 ? ("文件 " + Fmt(dl.Size) + "，") : "未取到大小，")
                            + "切成 " + dl.SegCount + " 片，"
                            + (dl.SingleMode ? "单连接顺序下载中…" : dl.Concurrency + " 连接并发下载中…"));
                    });
                    dl.Run();

                    BeginInvoke((Action)delegate
                    {
                        if (dl.Finished)
                        {
                            autoRetry = 0;
                            prog.Value = prog.Maximum;
                            lblBig.Text = "完成  " + Fmt(dl.Size);
                            lblSmall.Text = "100%";
                            SetStatus("已保存到 " + save);
                            btnOpen.Enabled = true;
                            ResetButtons(true);
                            try { System.Media.SystemSounds.Asterisk.Play(); } catch { }
                            VerifyAsync(save, lastDigest);
                            string own, nm, tg;
                            if (GhApi.TryParseRepo(url, out own, out nm, out tg))
                            {
                                string tagText = cboVer.Items.Count > 0 ? cboVer.Cur.Split(' ')[0] : "";
                                Store.MarkInstalled(own + "/" + nm, tagText);
                                Store.Log("down", own + "/" + nm, Path.GetFileName(save) + "　" + Fmt(dl.Size));
                            }
                            else Store.Log("down", Path.GetFileName(save), "直链　" + Fmt(dl.Size));
                            listSearch.Invalidate();
                            listTrend.Invalidate();
                            btnUnzip.Enabled = IsArchive(save);
                            if (Environment.GetEnvironmentVariable("FG_UNZIP") == "1" && btnUnzip.Enabled)
                                BeginInvoke((Action)delegate { ExtractArchive(); });
                            if (queue.Count > 0)
                            {
                                QJob qn = queue[0];
                                queue.RemoveAt(0);
                                forceUrl = qn.Url;
                                forceName = qn.Name;
                                SetStatus("队列还剩 " + queue.Count + " 个，继续下一个…");
                                StartDownload(true);
                            }
                            else DoAfterAction();
                        }
                        else if (dl.Stop) { SetStatus("已取消，已下的部分保留在 .part 里，可续传。"); ResetButtons(false); }
                        else
                        {
                            // 失败：自动换下一条通道重试（最多 2 次，已下部分保留可续传）
                            if (autoRetry < 2 && (probed.Count > 1 || lvChannels.Items.Count > 1) && !dl.Stop)
                            {
                                autoRetry++;
                                chRot++;
                                ResetButtons(false);
                                SetStatus("这条通道失败（" + (dl.LastError ?? "未知错误") + "），自动换下一条通道重试…（第 " + autoRetry + " 次）");
                                StartDownload(true);
                                return;
                            }
                            SetStatus(dl.LastError == null ? "下载异常结束。" : dl.LastError);
                            ResetButtons(false);
                        }
                    });
                }
                catch (Exception ex)
                {
                    BeginInvoke((Action)delegate { SetStatus("出错：" + ex.Message); ResetButtons(false); });
                }
            });
            dlThread.IsBackground = true;
            dlThread.Start();
        }

        void ResetButtons(bool finished)
        {
            btnStart.Enabled = true;
            btnProbe.Enabled = true;
            btnPause.Enabled = false;
            btnCancel.Enabled = false;
            if (finished) btnPause.Text = "暂停";
        }

        // 同名文件自动加 (1)(2)，不覆盖、不弹窗
        public static string UniquePath(string path)
        {
            if (!File.Exists(path)) return path;
            string dir = Path.GetDirectoryName(path);
            string baseName = Path.GetFileNameWithoutExtension(path);
            string ext = Path.GetExtension(path);
            for (int i = 1; i < 1000; i++)
            {
                string p = Path.Combine(dir, baseName + " (" + i + ")" + ext);
                if (!File.Exists(p)) return p;
            }
            return path;
        }

        // 下载完成后比对 GitHub 提供的 sha256（老资产没有 digest 时跳过）
        void VerifyAsync(string file, string expect)
        {
            if (expect == null || expect.Length != 64) return;
            SetStatus("已保存到 " + file + "，正在校验 SHA256…");
            ThreadPool.QueueUserWorkItem(delegate
            {
                string got = "";
                try
                {
                    using (FileStream fs = File.OpenRead(file))
                    using (System.Security.Cryptography.SHA256 sha = System.Security.Cryptography.SHA256.Create())
                        got = BitConverter.ToString(sha.ComputeHash(fs)).Replace("-", "").ToLowerInvariant();
                }
                catch { return; }
                try
                {
                    BeginInvoke((Action)delegate
                    {
                        if (got == expect)
                            SetStatus("已保存到 " + file + "　✔ SHA256 校验通过（与 GitHub 官方一致）");
                        else
                            SetStatus("⚠ SHA256 不一致：官方 " + expect.Substring(0, 12) + "… 实际 " + got.Substring(0, 12)
                                + "…　文件可能被中转节点改动，建议换通道重下");
                    });
                }
                catch { }
            });
        }

        void TogglePause()
        {
            if (dl == null) return;
            if (dl.Pause) { dl.Pause = false; btnPause.Text = "暂停"; SetStatus("继续下载…"); }
            else { dl.Pause = true; btnPause.Text = "继续"; SetStatus("已暂停。"); }
        }

        void OpenFolder()
        {
            try
            {
                if (dl != null && dl.Finished) Process.Start("explorer.exe", "/select,\"" + dl.SavePath + "\"");
                else if (Directory.Exists(inSave.Text)) Process.Start("explorer.exe", "\"" + inSave.Text + "\"");
            }
            catch { }
        }

        void OnTick()
        {
            if (dl == null) return;
            long cur = dl.BytesCompleted();
            DateTime now = DateTime.Now;
            double dt = (now - lastTick).TotalSeconds;
            double spd = dt > 0.2 ? (cur - lastBytes) / dt : 0;
            lastBytes = cur;
            lastTick = now;

            if (dl.Size > 0)
            {
                prog.Value = (int)Math.Min(1000, cur * 1000 / dl.Size);
                lblBig.Text = Fmt(cur) + " / " + Fmt(dl.Size);
                lblSmall.Text = (cur * 100.0 / dl.Size).ToString("0.0") + "%   " + Fmt((long)spd) + "/s"
                    + (spd > 1024 ? ("   剩 " + Eta(dl.Size - cur, spd)) : "");
            }
            else
            {
                lblBig.Text = "已下 " + Fmt(cur);
                lblSmall.Text = Fmt((long)spd) + "/s";
            }
            tickCount++;
            if (tickCount % 2 == 0) spark.Push(spd);
        }

        public static string Fmt(long bytes)
        {
            if (bytes < 1024) return bytes + " B";
            if (bytes < 1048576) return (bytes / 1024.0).ToString("0.0") + " KB";
            if (bytes < 1073741824) return (bytes / 1048576.0).ToString("0.0") + " MB";
            return (bytes / 1073741824.0).ToString("0.00") + " GB";
        }

        static string Eta(long remain, double spd)
        {
            if (spd <= 1) return "—";
            long sec = (long)(remain / spd);
            if (sec < 60) return sec + " 秒";
            if (sec < 3600) return (sec / 60) + " 分";
            return (sec / 3600) + " 小时";
        }

        [System.Runtime.InteropServices.DllImport("dwmapi.dll")]
        static extern int DwmSetWindowAttribute(IntPtr hwnd, int attr, ref int val, int size);

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            try
            {
                int on = 1;
                DwmSetWindowAttribute(Handle, 20, ref on, 4);
            }
            catch { }
        }

        protected override void OnShown(EventArgs e)
        {
            base.OnShown(e);
            WindowState = FormWindowState.Normal;
            RecalcScale();
            try
            {
                Rectangle wa = Screen.PrimaryScreen.WorkingArea;
                Location = new Point(wa.Left + Math.Max(0, (wa.Width - Width) / 2), wa.Top + Math.Max(0, (wa.Height - Height) / 2));
            }
            catch { }
            lvFiles.ApplyDark();
            lvChannels.ApplyDark();
            lvFiles.FitColumns();
            lvChannels.FitColumns();
            Visible = true;
            Activate();
        }

        protected override void OnFormClosing(FormClosingEventArgs e)
        {
            if (closingToTray && chkTray.Checked && e.CloseReason != CloseReason.WindowsShutDown)
            {
                e.Cancel = true;
                Hide();
                if (tray != null)
                {
                    try { tray.ShowBalloonTip(1200, "极速 GitHub", "已收到托盘，Ctrl+Alt+G 随时唤出", ToolTipIcon.None); } catch { }
                }
                return;
            }
            if (dl != null && dlThread != null && dlThread.IsAlive)
            {
                DialogResult r = MessageBox.Show(this, "还在下载，确定退出吗？\n（已下的部分会保留，下次可以续传）", "确认退出",
                    MessageBoxButtons.YesNo, MessageBoxIcon.Question);
                if (r != DialogResult.Yes) { e.Cancel = true; return; }
                dl.Stop = true;
            }
            SaveCfg();
            if (watch != null) watch.Stop();
            if (tray != null) { tray.Visible = false; tray.Dispose(); tray = null; }
            try { UnregisterHotKey(Handle, hotkeyId); } catch { }
            base.OnFormClosing(e);
        }

        // ==================== v4.3：队列 / 解压 / 完成动作 / 托盘 / 热键 / 剪贴板 ====================

        [System.Runtime.InteropServices.DllImport("user32.dll")]
        static extern bool RegisterHotKey(IntPtr hWnd, int id, uint fsModifiers, uint vk);
        [System.Runtime.InteropServices.DllImport("user32.dll")]
        static extern bool UnregisterHotKey(IntPtr hWnd, int id);

        protected override void WndProc(ref Message m)
        {
            if (m.Msg == 0x0312 && m.WParam.ToInt32() == hotkeyId) { ShowMainWindow(); FocusSearch(); return; }
            base.WndProc(ref m);
        }

        void ShowMainWindow()
        {
            closingToTray = true;
            Show();
            if (WindowState == FormWindowState.Minimized) WindowState = FormWindowState.Normal;
            Activate();
            BringToFront();
        }

        void FocusSearch() { try { SelectTab(0); inSearch.Focus(); } catch { } }

        long LimitBps()
        {
            long[] v = { 0, 2L * 1024 * 1024, 1L * 1024 * 1024, 512L * 1024, 256L * 1024, 128L * 1024 };
            int i = cboLimit.SelectedIndex;
            return i > 0 && i < v.Length ? v[i] : 0;
        }

        bool IsArchive(string f)
        {
            string x = f.ToLower();
            return x.EndsWith(".zip") || x.EndsWith(".7z") || x.EndsWith(".rar")
                || x.EndsWith(".tar.gz") || x.EndsWith(".tgz") || x.EndsWith(".tar");
        }

        void ExtractArchive()
        {
            string f = dl != null && dl.Finished ? dl.SavePath : savedPath;
            if (string.IsNullOrEmpty(f) || !File.Exists(f)) { SetStatus("还没有可解压的文件。"); return; }
            if (!IsArchive(f)) { SetStatus("这个文件不是压缩包。"); return; }
            string low = f.ToLower();
            if (low.EndsWith(".7z") || low.EndsWith(".rar"))
            {
                SetStatus("内置解压只支持 zip / tar.gz；这个格式请用 7-Zip 打开。");
                try { Process.Start("explorer.exe", "/select,\"" + f + "\""); } catch { }
                return;
            }
            string baseName = Path.GetFileNameWithoutExtension(f);
            if (low.EndsWith(".tar.gz")) baseName = Path.GetFileNameWithoutExtension(baseName);
            string dir = Path.Combine(Path.GetDirectoryName(f), baseName);
            btnUnzip.Enabled = false;
            SetStatus("正在解压到 " + dir + " …");

            Thread th = new Thread(delegate ()
            {
                string err = null;
                try
                {
                    if (!Directory.Exists(dir)) Directory.CreateDirectory(dir);
                    ProcessStartInfo psi = new ProcessStartInfo("tar.exe", "-xf \"" + f + "\" -C \"" + dir + "\"");
                    psi.CreateNoWindow = true;
                    psi.UseShellExecute = false;
                    psi.RedirectStandardError = true;
                    psi.RedirectStandardOutput = true;
                    Process pr = Process.Start(psi);
                    string e2 = pr.StandardError.ReadToEnd();
                    pr.StandardOutput.ReadToEnd();
                    pr.WaitForExit();
                    if (pr.ExitCode != 0) err = (e2.Trim().Length > 0 ? e2.Trim() : ("tar 退出码 " + pr.ExitCode));
                    if (err == null) Flatten(dir);
                }
                catch (Exception ex) { err = ex.Message; }
                BeginInvoke((Action)delegate
                {
                    if (err != null && err.Length > 0)
                    {
                        SetStatus("解压失败：" + err);
                        btnUnzip.Enabled = true;
                    }
                    else
                    {
                        SetStatus("已解压到 " + dir);
                        try { Process.Start("explorer.exe", "\"" + dir + "\""); } catch { }
                    }
                });
            });
            th.IsBackground = true;
            th.Start();
        }

        // 压缩包里如果只有一个和目录同名的顶层文件夹，把内容提上来，避免 A/A/ 两层
        void Flatten(string dir)
        {
            try
            {
                string[] subs = Directory.GetDirectories(dir);
                string[] files = Directory.GetFiles(dir);
                if (subs.Length != 1 || files.Length != 0) return;
                DirectoryInfo child = new DirectoryInfo(subs[0]);
                foreach (FileInfo f in child.GetFiles()) f.MoveTo(Path.Combine(dir, f.Name));
                foreach (DirectoryInfo d in child.GetDirectories()) d.MoveTo(Path.Combine(dir, d.Name));
                try { child.Delete(true); } catch { }
            }
            catch { }
        }

        void DoAfterAction()        {
            int i = cboAfter.SelectedIndex;
            if (i == 1) { OpenFolder(); }
            else if (i == 2)
            {
                SetStatus("10 秒后关机（要反悔：Win+R 输入 shutdown /a）");
                try { Process.Start("shutdown.exe", "/s /t 10"); } catch { }
            }
            else if (i == 3)
            {
                SetStatus("正在让电脑进入睡眠…");
                try { Process.Start("rundll32.exe", "powrprof.dll,SetSuspendState 0,1,0"); } catch { }
            }
        }

        void SetupTray()
        {
            if (tray != null) return;
            try
            {
                tray = new NotifyIcon();
                try { tray.Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { }
                if (tray.Icon == null) tray.Icon = SystemIcons.Application;
                tray.Text = "极速 GitHub";
                ContextMenuStrip m = new ContextMenuStrip();
                m.BackColor = T.Card;
                m.ForeColor = T.Text;
                ToolStripMenuItem a1 = new ToolStripMenuItem("显示窗口（Ctrl+Alt+G）");
                a1.Click += delegate { ShowMainWindow(); };
                ToolStripMenuItem a2 = new ToolStripMenuItem("解析剪贴板里的地址");
                a2.Click += delegate { lastClip = ""; ParseClipboard(true); };
                ToolStripMenuItem a3 = new ToolStripMenuItem("退出");
                a3.Click += delegate { closingToTray = false; if (tray != null) tray.Visible = false; Close(); };
                m.Items.Add(a1);
                m.Items.Add(a2);
                m.Items.Add(new ToolStripSeparator());
                m.Items.Add(a3);
                tray.ContextMenuStrip = m;
                tray.DoubleClick += delegate { ShowMainWindow(); };
                tray.BalloonTipClicked += delegate { if (clipPending.Length > 0) OpenFromClip(); };
                tray.Visible = true;
                RegisterHotKey(Handle, hotkeyId, 0x0003, 0x47);
            }
            catch { }
        }

        void StartWatch()
        {
            watch = new System.Windows.Forms.Timer();
            watch.Interval = 1500;
            watch.Tick += delegate { ParseClipboard(false); CheckPending(); };
            watch.Start();
        }

        void ParseClipboard(bool manual)
        {
            string t2;
            try { if (!Clipboard.ContainsText()) return; t2 = Clipboard.GetText().Trim(); }
            catch { return; }
            if (t2.Length == 0 || t2 == lastClip) return;
            lastClip = t2;
            if (!LooksGitHub(t2)) return;
            clipPending = t2;
            if (manual) { OpenFromClip(); return; }
            if (!chkClip.Checked) return;
            try { if (tray != null) tray.ShowBalloonTip(1800, "发现 GitHub 地址", "点这里直接载入下载页", ToolTipIcon.Info); } catch { }
        }

        bool LooksGitHub(string s)
        {
            string x = s.ToLower();
            return (x.StartsWith("http://") || x.StartsWith("https://")) && x.IndexOf("github.com") >= 0;
        }

        void OpenFromClip()
        {
            if (clipPending.Length == 0) return;
            ShowMainWindow();
            LoadUrlToDownload(clipPending);
            clipPending = "";
        }

        void LoadUrlToDownload(string url)
        {
            SelectTab(2);
            inUrl.Text = url;
            lastDigest = "";
            SetStatus("已载入地址，正在解析…");
            ParseAsync();
        }

        void CheckPending()
        {
            try
            {
                string pp = Path.Combine(Application.StartupPath, "pending.txt");
                if (!File.Exists(pp)) return;
                string s = File.ReadAllText(pp, Encoding.UTF8).Trim();
                try { File.Delete(pp); } catch { }
                if (s.Length == 0) return;
                if (s == "ACTIVATE") ShowMainWindow();
                else { ShowMainWindow(); LoadUrlToDownload(s); }
            }
            catch { }
        }

        void BatchImport()
        {
            OpenFileDialog d = new OpenFileDialog();
            d.Title = "选择地址清单（一行一个 GitHub 文件地址）";
            d.Filter = "文本文件|*.txt;*.list;*.ini|所有文件|*.*";
            if (d.ShowDialog(this) != DialogResult.OK) return;
            ImportList(d.FileName);
        }

        void ImportList(string file)
        {
            string[] lines;
            try { lines = File.ReadAllLines(file, Encoding.UTF8); }
            catch (Exception ex) { SetStatus("读不了这个文件：" + ex.Message); return; }

            int ok = 0, page = 0, bad = 0;
            foreach (string raw in lines)
            {
                string s = raw.Trim();
                if (s.Length == 0 || s.StartsWith("#")) continue;
                if (!LooksGitHub(s)) { bad++; continue; }
                bool direct = s.IndexOf("/releases/download/") >= 0
                    || s.IndexOf("raw.githubusercontent.com") >= 0
                    || s.IndexOf("/archive/") >= 0;
                if (!direct) { page++; continue; }
                bool dup = false;
                foreach (QJob q in queue) if (q.Url == s) { dup = true; break; }
                if (dup) continue;
                queue.Add(new QJob { Url = s, Name = "" });
                ok++;
            }
            SetStatus("批量导入 " + ok + " 个文件地址入队" + (page > 0 ? "；" + page + " 个是仓库页，需单个解析" : "") + (bad > 0 ? "；" + bad + " 行不是 GitHub 地址" : "") + "。排队共 " + queue.Count + " 个。");
            if (!(dlThread != null && dlThread.IsAlive) && queue.Count > 0)
            {
                QJob qn = queue[0];
                queue.RemoveAt(0);
                forceUrl = qn.Url;
                forceName = qn.Name;
                StartDownload(true);
            }
        }
    }

    class QJob
    {
        public string Url = "";
        public string Name = "";
    }

    // 搜索筛选弹窗：语言 / 星标 / 更新时间，拼成 GitHub 原生限定符
    class FilterForm : Form
    {
        public string Lang = "", Stars = "", Pushed = "";

        static readonly string[] LangCodes = { "", "Go", "Python", "JavaScript", "TypeScript", "Rust", "C#", "C++", "Java", "Kotlin", "Swift", "Shell", "C", "PHP", "Lua", "Dart" };
        static readonly string[] LangNames = { "不限语言", "Go", "Python", "JavaScript", "TypeScript", "Rust", "C#", "C++", "Java", "Kotlin", "Swift", "Shell", "C", "PHP", "Lua", "Dart" };
        static readonly string[] StarNames = { "不限星标", "50 星以上", "200 星以上", "1000 星以上", "5000 星以上", "10000 星以上" };
        static readonly string[] StarVals = { "", ">=50", ">=200", ">=1000", ">=5000", ">=10000" };
        static readonly string[] PushNames = { "不限时间", "最近一周有提交", "最近一月有提交", "最近三月有提交", "最近一年有提交" };
        static readonly string[] PushVals = { "", "7", "30", "90", "365" };

        public FilterForm(string lang, string stars, string pushed)
        {
            float s = T.Scale; if (s < 0.9f) s = 0.9f;
            Text = "搜索筛选";
            FormBorderStyle = FormBorderStyle.FixedDialog;
            StartPosition = FormStartPosition.CenterParent;
            MaximizeBox = false; MinimizeBox = false; ShowInTaskbar = false;
            BackColor = T.Bg; ForeColor = T.Text;
            ClientSize = new Size((int)(620 * s), (int)(356 * s));
            Font = new Font("Microsoft YaHei UI", 9f * s);

            Label t = new Label();
            t.Text = "筛选搜索结果";
            t.Font = new Font("Microsoft YaHei UI", 14f * s, FontStyle.Bold);
            t.ForeColor = T.Text;
            t.SetBounds((int)(26 * s), (int)(20 * s), (int)(560 * s), (int)(32 * s));
            Controls.Add(t);

            Label tip = new Label();
            tip.Text = "条件会拼成 GitHub 原生语法（如 language:go、stars:>=1000）\r\n只在搜索时生效，切到别的页面也不会丢。";
            tip.ForeColor = T.Dim2;
            tip.SetBounds((int)(26 * s), (int)(54 * s), (int)(580 * s), (int)(46 * s));
            Controls.Add(tip);

            Sel cLang = new Sel();
            cLang.AddItems(LangNames);
            cLang.SelectedIndex = Math.Max(0, Array.IndexOf(LangCodes, lang));
            AddRow("语言", cLang, 104, s);

            Sel cStars = new Sel();
            cStars.AddItems(StarNames);
            cStars.SelectedIndex = Math.Max(0, Array.IndexOf(StarVals, stars));
            AddRow("星标", cStars, 158, s);

            Sel cPush = new Sel();
            cPush.AddItems(PushNames);
            cPush.SelectedIndex = Math.Max(0, Array.IndexOf(PushVals, pushed));
            AddRow("更新时间", cPush, 212, s);

            FlatBtn ok = new FlatBtn();
            ok.Text = "应用筛选";
            ok.Primary = true;
            ok.SetBounds((int)(26 * s), (int)(278 * s), (int)(130 * s), (int)(40 * s));
            ok.Click += delegate
            {
                Lang = LangCodes[Math.Max(0, cLang.SelectedIndex)];
                Stars = StarVals[Math.Max(0, cStars.SelectedIndex)];
                Pushed = PushVals[Math.Max(0, cPush.SelectedIndex)];
                DialogResult = DialogResult.OK;
                Close();
            };
            Controls.Add(ok);

            FlatBtn clr = new FlatBtn();
            clr.Text = "清除筛选";
            clr.Ghost = true;
            clr.SetBounds((int)(166 * s), (int)(278 * s), (int)(110 * s), (int)(40 * s));
            clr.Click += delegate
            {
                Lang = ""; Stars = ""; Pushed = "";
                DialogResult = DialogResult.OK;
                Close();
            };
            Controls.Add(clr);

            FlatBtn cancel = new FlatBtn();
            cancel.Text = "取消";
            cancel.Ghost = true;
            cancel.SetBounds((int)(286 * s), (int)(278 * s), (int)(90 * s), (int)(40 * s));
            cancel.Click += delegate { DialogResult = DialogResult.Cancel; Close(); };
            Controls.Add(cancel);
        }

        void AddRow(string caption, Control ctl, int y, float s)
        {
            Label l = new Label();
            l.Text = caption;
            l.ForeColor = T.Dim;
            l.SetBounds((int)(26 * s), (int)((y + 5) * s), (int)(90 * s), (int)(24 * s));
            Controls.Add(l);
            ctl.SetBounds((int)(120 * s), (int)(y * s), (int)(300 * s), (int)(30 * s));
            Controls.Add(ctl);
        }
    }

    // 设备码登录弹窗：显示 8 位码 → 浏览器授权 → 自动取 Token
    // 设备码登录弹窗：显示 8 位码 → 浏览器授权 → 自动取 Token
    class DeviceLoginForm : Form
    {
        public string Token = "";
        public string Login = "";
        public string Error = "";
        public bool UseManual = false;

        Label lblCode, lblState;
        System.Windows.Forms.Timer tmr;
        DateTime deadline;
        DateTime lastCheck;
        string lastResult = "还没开始检查";
        bool busy;
        FlatBtn btnCheck;

        public DeviceLoginForm()
        {
            float s = T.Scale; if (s < 0.9f) s = 0.9f;
            Text = "用 GitHub 登录";
            FormBorderStyle = FormBorderStyle.FixedDialog;
            StartPosition = FormStartPosition.CenterParent;
            MaximizeBox = false; MinimizeBox = false; ShowInTaskbar = false;
            BackColor = T.Bg; ForeColor = T.Text;
            ClientSize = new Size((int)(640 * s), (int)(380 * s));
            Font = new Font("Microsoft YaHei UI", 9f * s);

            Label t = new Label();
            t.Text = "用 GitHub 账号登录";
            t.Font = new Font("Microsoft YaHei UI", 15f * s, FontStyle.Bold);
            t.ForeColor = T.Text;
            t.SetBounds((int)(28 * s), (int)(20 * s), (int)(570 * s), (int)(34 * s));
            Controls.Add(t);

            Label tip = new Label();
            tip.Text = "① 复制下面这串代码　② 在打开的网页里粘贴并点 Authorize　③ 回到这里会自动完成";
            tip.ForeColor = T.Dim;
            tip.SetBounds((int)(28 * s), (int)(62 * s), (int)(584 * s), (int)(24 * s));
            Controls.Add(tip);

            lblCode = new Label();
            lblCode.Text = GhDevice.UserCode;
            lblCode.Font = new Font("Consolas", 26f * s, FontStyle.Bold);
            lblCode.ForeColor = T.Accent;
            lblCode.SetBounds((int)(28 * s), (int)(92 * s), (int)(560 * s), (int)(50 * s));
            Controls.Add(lblCode);

            FlatBtn btnOpen = new FlatBtn();
            btnOpen.Text = "复制代码并打开浏览器";
            btnOpen.Primary = true;
            btnOpen.SetBounds((int)(28 * s), (int)(150 * s), (int)(250 * s), (int)(42 * s));
            btnOpen.Click += delegate { CopyAndOpen(); };
            Controls.Add(btnOpen);

            FlatBtn btnCopy = new FlatBtn();
            btnCopy.Text = "只复制代码";
            btnCopy.Ghost = true;
            btnCopy.SetBounds((int)(290 * s), (int)(150 * s), (int)(140 * s), (int)(42 * s));
            btnCopy.Click += delegate { try { Clipboard.SetText(GhDevice.UserCode); } catch { } lblState.Text = "代码已复制：" + GhDevice.UserCode; };
            Controls.Add(btnCopy);

            FlatBtn btnCancel = new FlatBtn();
            btnCancel.Text = "取消";
            btnCancel.Ghost = true;
            btnCancel.SetBounds((int)(442 * s), (int)(150 * s), (int)(110 * s), (int)(42 * s));
            btnCancel.Click += delegate { try { tmr.Stop(); } catch { } DialogResult = DialogResult.Cancel; Close(); };
            Controls.Add(btnCancel);

            btnCheck = new FlatBtn();
            btnCheck.Text = "我已授权 · 立即检查";
            btnCheck.Ghost = true;
            btnCheck.SetBounds((int)(28 * s), (int)(202 * s), (int)(196 * s), (int)(40 * s));
            btnCheck.Click += delegate { RunPoll(true); };
            Controls.Add(btnCheck);

            FlatBtn btnManual = new FlatBtn();
            btnManual.Text = "改用手动 Token";
            btnManual.Ghost = true;
            btnManual.SetBounds((int)(236 * s), (int)(202 * s), (int)(164 * s), (int)(40 * s));
            btnManual.Click += delegate { UseManual = true; try { tmr.Stop(); } catch { } Close(); };
            Controls.Add(btnManual);

            lblState = new Label();
            lblState.Text = "请先复制代码并在浏览器里授权…";
            lblState.ForeColor = T.Dim;
            lblState.SetBounds((int)(28 * s), (int)(252 * s), (int)(584 * s), (int)(84 * s));
            Controls.Add(lblState);

            Label hint = new Label();
            hint.Text = "浏览器打不开 github.com、或者这里一直没反应？多半是网络/代理不通，点「改用手动 Token」最快。";
            hint.ForeColor = T.Dim2;
            hint.SetBounds((int)(28 * s), (int)(340 * s), (int)(584 * s), (int)(22 * s));
            Controls.Add(hint);

            tmr = new System.Windows.Forms.Timer();
            tmr.Interval = Math.Max(5, GhDevice.Interval) * 1000;
            tmr.Tick += delegate { RunPoll(false); };
        }

        void CopyAndOpen()
        {
            try { Clipboard.SetText(GhDevice.UserCode); } catch { }
            lblState.Text = "代码已复制，正在打开浏览器…";
            try { Process.Start(GhDevice.VerifyUrl); } catch { lblState.Text = "打不开浏览器，手动访问 " + GhDevice.VerifyUrl; }
        }

        protected override void OnShown(EventArgs e)
        {
            base.OnShown(e);
            deadline = DateTime.Now.AddSeconds(GhDevice.ExpiresIn);
            CopyAndOpen();
            tmr.Start();
        }

        void RunPoll(bool force)
        {
            if (busy) { if (force) lblState.Text = "上一次检查还没返回，稍等一下…"; return; }
            int left = (int)(deadline - DateTime.Now).TotalSeconds;
            if (left <= 0)
            {
                tmr.Stop();
                Error = "登录码已过期，请关掉窗口重新点「登录 GitHub」";
                lblState.Text = Error;
                return;
            }
            if (force) { lblState.Text = "正在向 GitHub 查询授权结果…"; }

            busy = true;
            ThreadPool.QueueUserWorkItem(delegate
            {
                bool pend; string err;
                string tk = GhDevice.Poll(out pend, out err);
                try
                {
                    BeginInvoke((Action)delegate
                    {
                        busy = false;
                        lastCheck = DateTime.Now;
                        int lf = (int)(deadline - DateTime.Now).TotalSeconds;
                        if (tk != null)
                        {
                            Token = tk;
                            try { tmr.Stop(); } catch { }
                            lblState.Text = "登录成功，正在取账号信息…";
                            string nm, e2;
                            GhAccount.Token = tk;
                            string lg = GhAccount.Me(out nm, out e2);
                            Login = lg != null ? lg : "";
                            DialogResult = DialogResult.OK;
                            Close();
                            return;
                        }
                        if (err != null)
                        {
                            lastResult = err;
                            Error = err;
                            lblState.Text = err + "\r\n（" + lastCheck.ToString("HH:mm:ss") + " 检查）"
                                + "\r\n如果是网络问题，先在设置页填代理，或点「改用手动 Token」。";
                            return;
                        }
                        lastResult = pend ? "尚未授权（等待中）" : "未知状态";
                        string extra = GhDevice.LastMsg;
                        lblState.Text = "等待你在浏览器里授权…（剩余 " + (lf / 60) + ":" + (lf % 60).ToString("00") + "）\r\n"
                            + "最后检查 " + lastCheck.ToString("HH:mm:ss") + "：" + lastResult
                            + (extra.Length > 0 ? "\r\n" + extra : "")
                            + "\r\n授权完成后若这里不动，点上面的「我已授权 · 立即检查」。";
                    });
                }
                catch { }
            });
        }

        protected override void OnFormClosing(FormClosingEventArgs e)
        {
            try { tmr.Stop(); tmr.Dispose(); } catch { }
            base.OnFormClosing(e);
        }
    }
}